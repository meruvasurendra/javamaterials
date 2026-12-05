import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Function;

public final class ConcurrencyLab {
    public static void main(String[] args) throws Exception {
        boundedPipeline();
        frequencyCounter();
        opposingTransfers();
        parallelOverview();
        virtualThreadBulkhead();
        singleFlightCache();
        System.out.println("All six concurrency labs passed.");
    }

    private static void boundedPipeline() throws Exception {
        var queue = new ArrayBlockingQueue<Integer>(2);
        var values = new ArrayList<Integer>(); // only the consumer modifies it
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<?> producer = executor.submit(() -> {
                for (int i = 1; i <= 5; i++) queue.put(i);
                queue.put(0); // sentinel is outside the data contract
                return null;
            });
            Future<?> consumer = executor.submit(() -> {
                for (int item; (item = queue.take()) != 0;) values.add(item);
                return null;
            });
            try {
                consumer.get(3, TimeUnit.SECONDS);
                producer.get(3, TimeUnit.SECONDS);
            } finally {
                producer.cancel(true);
                consumer.cancel(true);
            }
        }
        require(values.equals(List.of(1, 2, 3, 4, 5)), "Queue drain");
    }

    private static void frequencyCounter() throws Exception {
        var exact = new ConcurrentHashMap<String, Integer>();
        var counters = new ConcurrentHashMap<String, LongAdder>();
        var workers = new ArrayList<Future<?>>();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 8; i++) {
                workers.add(executor.submit(() -> {
                    for (int j = 0; j < 1000; j++) {
                        exact.merge("java", 1, Integer::sum);
                        counters.computeIfAbsent("java", key -> new LongAdder()).increment();
                    }
                }));
            }
            awaitAll(workers);
        }
        require(exact.get("java") == 8000 && counters.get("java").sum() == 8000, "Final counts");
    }

    private static void opposingTransfers() throws Exception {
        var a = new Account(1, 1000);
        var b = new Account(2, 1000);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = executor.submit(() -> {
                start.await();
                for (int i = 0; i < 100; i++) transfer(a, b, 1);
                return null;
            });
            var second = executor.submit(() -> {
                start.await();
                for (int i = 0; i < 100; i++) transfer(b, a, 1);
                return null;
            });
            start.countDown();
            awaitAll(List.of(first, second));
        }
        require(a.balance == 1000 && b.balance == 1000, "Transfer conservation");
    }

    private static void transfer(Account from, Account to, long amount) {
        if (from == to) return;
        Account first = from.id < to.id ? from : to;
        Account second = first == from ? to : from;
        synchronized (first) {
            synchronized (second) {
                if (amount <= 0 || from.balance < amount) throw new IllegalArgumentException();
                long updated = Math.addExact(to.balance, amount);
                from.balance -= amount;
                to.balance = updated;
            }
        }
    }

    private static void parallelOverview() {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var profile = CompletableFuture.supplyAsync(() -> "profile", executor);
            var balance = CompletableFuture.supplyAsync(() -> "balance", executor);
            var rewards = CompletableFuture.<String>supplyAsync(() -> {
                throw new IllegalStateException("Optional service unavailable");
            }, executor).exceptionally(error -> "rewards-unavailable");
            var result = CompletableFuture.allOf(profile, balance, rewards)
                .orTimeout(2, TimeUnit.SECONDS)
                .thenApply(ignored -> List.of(profile.join(), balance.join(), rewards.join()))
                .join();
            require(result.equals(List.of("profile", "balance", "rewards-unavailable")),
                "Parallel aggregation");
        }
    }

    private static void virtualThreadBulkhead() throws Exception {
        var permits = new Semaphore(4);
        var atLimit = new CountDownLatch(4);
        var release = new CountDownLatch(1);
        var active = new AtomicInteger();
        var maximum = new AtomicInteger();
        var workers = new ArrayList<Future<?>>();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            try {
                for (int i = 0; i < 40; i++) {
                    workers.add(executor.submit(() -> {
                        permits.acquire();
                        try {
                            maximum.accumulateAndGet(active.incrementAndGet(), Math::max);
                            atLimit.countDown();
                            release.await();
                        } finally {
                            active.decrementAndGet();
                            permits.release();
                        }
                        return null;
                    }));
                }
                require(atLimit.await(3, TimeUnit.SECONDS), "Four concurrent holders");
            } finally {
                release.countDown();
            }
            awaitAll(workers);
        }
        require(maximum.get() == 4 && active.get() == 0 && permits.availablePermits() == 4,
            "Downstream concurrency bound");
    }

    private static void singleFlightCache() throws Exception {
        var cache = new SingleFlight<String, String>();
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var reads = new AtomicInteger();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            try {
                var first = executor.submit(() -> cache.get("policy", key -> {
                    reads.incrementAndGet();
                    entered.countDown();
                    try {
                        if (!release.await(3, TimeUnit.SECONDS)) throw new IllegalStateException();
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        throw new CompletionException(interrupted);
                    }
                    return "cancel-before-dispatch";
                }));
                require(entered.await(3, TimeUnit.SECONDS), "Loader entered");
                var second = executor.submit(() -> cache.get("policy", key -> {
                    throw new AssertionError("Duplicate load");
                }));
                release.countDown();
                require(first.get(3, TimeUnit.SECONDS).equals(second.get(3, TimeUnit.SECONDS)),
                    "Shared result");
            } finally {
                release.countDown();
            }
        }
        require(reads.get() == 1, "One load per key");

        try {
            cache.get("temporary", key -> { throw new IllegalStateException("Transient failure"); });
            throw new AssertionError("Failure expected");
        } catch (CompletionException expected) {
            require(expected.getCause() instanceof IllegalStateException, "Preserved cause");
        }
        require(cache.get("temporary", key -> "retry-ok").equals("retry-ok"), "Failed entry removed");
    }

    private static void awaitAll(List<? extends Future<?>> work) throws Exception {
        for (Future<?> task : work) task.get(3, TimeUnit.SECONDS);
    }

    private static void require(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }

    private static final class Account {
        final long id;
        long balance;
        Account(long id, long balance) {
            this.id = id;
            this.balance = balance;
        }
    }

    // Teaching implementation. Successful values remain until the process exits.
    private static final class SingleFlight<K, V> {
        private final ConcurrentHashMap<K, CompletableFuture<V>> entries = new ConcurrentHashMap<>();

        V get(K key, Function<K,V> loader) {
            var candidate = new CompletableFuture<V>();
            var prior = entries.putIfAbsent(key, candidate);
            if (prior != null) return prior.join();
            try {
                candidate.complete(loader.apply(key));
            } catch (RuntimeException failure) {
                candidate.completeExceptionally(failure);
                entries.remove(key, candidate);
            } catch (Error failure) {
                candidate.completeExceptionally(failure);
                entries.remove(key, candidate);
                throw failure;
            }
            return candidate.join();
        }
    }
}
