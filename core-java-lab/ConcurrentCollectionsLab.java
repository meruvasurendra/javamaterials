import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class ConcurrentCollectionsLab {
    public static void main(String[] args) throws Exception {
        copyOnWriteArrayList();
        copyOnWriteArraySet();
        concurrentSkipListSet();
        concurrentHashMap();
        concurrentSkipListMap();
        concurrentLinkedQueue();
        concurrentLinkedDeque();
        arrayBlockingQueue();
        linkedBlockingQueue();
        priorityBlockingQueue();
        delayQueue();
        synchronousQueue();
        linkedTransferQueue();
        linkedBlockingDeque();
        concurrentKeySet();
        interfaces();
        System.out.println("All 15 implementation examples and the interface examples passed.");
    }

    static void copyOnWriteArrayList() {
        var listeners = new CopyOnWriteArrayList<>(List.of("email", "sms"));
        Iterator<String> snapshot = listeners.iterator();
        listeners.remove("email");
        listeners.add("push");
        var observed = new ArrayList<String>();
        snapshot.forEachRemaining(observed::add);
        check(observed.equals(List.of("email", "sms")));
        check(listeners.equals(List.of("sms", "push")));
    }

    static void copyOnWriteArraySet() {
        var subscribers = new CopyOnWriteArraySet<>(List.of("email", "sms"));
        var snapshot = subscribers.iterator();
        check(!subscribers.add("email"));
        check(subscribers.add("push"));
        check(snapshot.next().equals("email"));
        check(snapshot.next().equals("sms") && !snapshot.hasNext());
        check(subscribers.size() == 3);
    }

    static void concurrentSkipListSet() {
        var ranges = new ConcurrentSkipListSet<Integer>(List.of(10, 30, 50, 70));
        NavigableSet<Integer> view = ranges.subSet(20, true, 60, false);
        ranges.add(40);
        check(ranges.ceiling(31) == 40);
        check(new ArrayList<>(view).equals(List.of(30, 40, 50)));
    }

    static void concurrentHashMap() throws Exception {
        ConcurrentMap<String, Integer> counts = new ConcurrentHashMap<>();
        var ready = new CountDownLatch(1);
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            Callable<Void> count = () -> {
                ready.await();
                for (int i = 0; i < 1000; i++) counts.merge("pen", 1, Integer::sum);
                return null;
            };
            var first = workers.submit(count);
            var second = workers.submit(count);
            ready.countDown();
            first.get(2, TimeUnit.SECONDS);
            second.get(2, TimeUnit.SECONDS);
        }
        check(counts.get("pen") == 2000);
        check(counts.replace("pen", 2000, 0));
        check(!counts.remove("pen", 2000));
    }

    static void concurrentSkipListMap() {
        ConcurrentNavigableMap<Integer, String> prices = new ConcurrentSkipListMap<>();
        prices.put(10, "bronze");
        prices.put(30, "silver");
        prices.put(50, "gold");
        var window = prices.subMap(10, true, 50, false);
        prices.put(20, "promo");
        check(prices.floorEntry(27).getValue().equals("promo"));
        check(new ArrayList<>(window.keySet()).equals(List.of(10, 20, 30)));
    }

    static void concurrentLinkedQueue() {
        var events = new ConcurrentLinkedQueue<String>();
        check(events.offer("A") && events.offer("B"));
        check(events.peek().equals("A"));
        check(events.poll().equals("A") && events.poll().equals("B"));
        check(events.poll() == null);
    }

    static void concurrentLinkedDeque() {
        var work = new ConcurrentLinkedDeque<String>();
        work.addLast("normal");
        work.addFirst("urgent");
        work.addLast("background");
        check(work.pollFirst().equals("urgent"));
        check(work.pollLast().equals("background"));
        check(work.pollFirst().equals("normal"));
    }

    static void arrayBlockingQueue() throws InterruptedException {
        BlockingQueue<String> queue = new ArrayBlockingQueue<>(2);
        queue.put("A");
        queue.put("B");
        check(!queue.offer("C"));
        check(queue.take().equals("A"));
        check(queue.offer("C", 100, TimeUnit.MILLISECONDS));
        check(queue.take().equals("B") && queue.take().equals("C"));
    }

    static void linkedBlockingQueue() throws InterruptedException {
        BlockingQueue<String> queue = new LinkedBlockingQueue<>(2);
        queue.put("invoice-1");
        queue.put("invoice-2");
        check(queue.remainingCapacity() == 0 && !queue.offer("invoice-3"));
        check(queue.take().equals("invoice-1"));
        check(queue.offer("invoice-3"));
    }

    record Job(String name, int priority, long sequence) {}

    static void priorityBlockingQueue() throws InterruptedException {
        var queue = new PriorityBlockingQueue<>(3, Comparator.comparingInt(Job::priority)
            .thenComparingLong(Job::sequence));
        queue.put(new Job("normal", 5, 0));
        queue.put(new Job("urgent-1", 1, 1));
        queue.put(new Job("urgent-2", 1, 2));
        check(queue.take().name().equals("urgent-1"));
        check(queue.take().name().equals("urgent-2"));
        check(queue.take().name().equals("normal"));
    }

    record Reminder(String name, long dueNanos) implements Delayed {
        @Override public long getDelay(TimeUnit unit) {
            return unit.convert(dueNanos - System.nanoTime(), TimeUnit.NANOSECONDS);
        }
        @Override public int compareTo(Delayed other) {
            return Long.compare(dueNanos, ((Reminder) other).dueNanos);
        }
    }

    static void delayQueue() throws InterruptedException {
        var reminders = new DelayQueue<Reminder>();
        long now = System.nanoTime();
        reminders.add(new Reminder("later", now + TimeUnit.MINUTES.toNanos(1)));
        reminders.add(new Reminder("due", now - 1));
        check(reminders.poll(1, TimeUnit.SECONDS).name().equals("due"));
        check(reminders.peek().name().equals("later"));
        check(reminders.poll() == null);
    }

    static void synchronousQueue() throws Exception {
        var queue = new SynchronousQueue<String>();
        check(!queue.offer("no receiver"));
        try (var worker = Executors.newVirtualThreadPerTaskExecutor()) {
            var consumer = worker.submit(() -> queue.poll(2, TimeUnit.SECONDS));
            check(queue.offer("handoff", 2, TimeUnit.SECONDS));
            check("handoff".equals(consumer.get(2, TimeUnit.SECONDS)));
            check(queue.isEmpty());
        }
    }

    static void linkedTransferQueue() throws Exception {
        TransferQueue<String> queue = new LinkedTransferQueue<>();
        check(!queue.tryTransfer("no receiver"));
        check(queue.offer("buffered"));
        check(queue.take().equals("buffered"));
        try (var worker = Executors.newVirtualThreadPerTaskExecutor()) {
            var consumer = worker.submit(() -> queue.poll(2, TimeUnit.SECONDS));
            check(queue.tryTransfer("accepted", 2, TimeUnit.SECONDS));
            check("accepted".equals(consumer.get(2, TimeUnit.SECONDS)));
        }
    }

    static void linkedBlockingDeque() throws InterruptedException {
        BlockingDeque<String> queue = new LinkedBlockingDeque<>(2);
        queue.putLast("normal");
        queue.putFirst("urgent");
        check(!queue.offerLast("over capacity"));
        check(queue.takeFirst().equals("urgent"));
        check(queue.takeLast().equals("normal"));
    }

    static void concurrentKeySet() throws Exception {
        Set<String> seen = ConcurrentHashMap.newKeySet();
        var accepted = new AtomicInteger();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Runnable accept = () -> {
                if (seen.add("event-42")) accepted.incrementAndGet();
            };
            var first = executor.submit(accept);
            var second = executor.submit(accept);
            first.get(2, TimeUnit.SECONDS);
            second.get(2, TimeUnit.SECONDS);
        }
        check(accepted.get() == 1 && seen.contains("event-42"));
    }

    static void interfaces() throws InterruptedException {
        ConcurrentMap<String, Integer> counts = new ConcurrentHashMap<>();
        check(counts.putIfAbsent("orders", 1) == null);
        check(counts.replace("orders", 1, 2));

        ConcurrentNavigableMap<Integer, String> book = new ConcurrentSkipListMap<>();
        book.put(10, "ten");
        check(book.ceilingKey(9) == 10);

        BlockingQueue<String> fifo = new ArrayBlockingQueue<>(1);
        check(fifo.offer("A", 100, TimeUnit.MILLISECONDS));
        check(fifo.take().equals("A"));

        BlockingDeque<String> deque = new LinkedBlockingDeque<>(1);
        deque.putFirst("urgent");
        check(deque.takeFirst().equals("urgent"));

        TransferQueue<String> transfers = new LinkedTransferQueue<>();
        check(!transfers.tryTransfer("needs receiver"));
        check(transfers.offer("can wait in queue"));
    }

    private static void check(boolean successful) {
        if (!successful) throw new AssertionError("Concurrent collection invariant failed");
    }
}
