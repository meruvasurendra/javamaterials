import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicStampedReference;

public final class CoreMechanismsLab {
    public static void main(String[] args) throws Exception {
        check(Math.multiplyExact(1024L, 4_000_000L) == 4_096_000_000L, "numeric promotion");
        String[] input = {"before"};
        replaceFirst(input);
        check(input[0].equals("changed"), "reference value");
        var amounts = List.of(new BigDecimal("2.0"), new BigDecimal("2.00"));
        check(new HashSet<>(amounts).size() == 2 && new TreeSet<>(amounts).size() == 1,
            "hash equality versus ordering");
        suppressedFailure();
        snapshotsAndGenerics();
        var buffer = ByteBuffer.allocate(8);
        buffer.put((byte) 65);
        buffer.flip();
        check(buffer.remaining() == 1 && buffer.get() == 'A', "ByteBuffer.flip");
        Clock fixed = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
        check(Instant.now(fixed).equals(Instant.parse("2026-01-01T00:00:00Z")), "fixed clock");
        check("😀".codePointCount(0, "😀".length()) == 1, "Unicode code point");
        var stamp = new AtomicStampedReference<>("A", 1);
        check(stamp.compareAndSet("A","B",1,2), "first stamped update");
        check(stamp.compareAndSet("B","A",2,3), "second stamped update");
        check(!stamp.compareAndSet("A","C",1,2), "stale stamp rejection");
        cancellation();
        System.out.println("All Core Java mechanism examples passed.");
    }

    static void replaceFirst(String[] values) {
        values[0] = "changed";
        values = new String[]{"local only"};
    }

    static void suppressedFailure() {
        try (AutoCloseable resource = () -> { throw new Exception("close"); }) {
            throw new IllegalStateException("body");
        } catch (Exception e) {
            check(e.getMessage().equals("body") && e.getSuppressed()[0].getMessage().equals("close"),
                "suppressed cleanup failure");
        }
    }

    static void snapshotsAndGenerics() {
        var source = new ArrayList<>(List.of(1,2));
        var view = Collections.unmodifiableList(source);
        var copy = List.copyOf(source);
        source.add(3);
        check(view.size() == 3 && copy.size() == 2, "copy versus wrapper");
        List<Number> destination = new ArrayList<>();
        appendAll(source, destination);
        check(destination.equals(List.of(1,2,3)), "bounded producer and consumer");
    }

    static <T> void appendAll(List<? extends T> input, List<? super T> output) {
        for (T value : input) output.add(value);
    }

    static void cancellation() throws Exception {
        var started = new CountDownLatch(1);
        var blocker = new CountDownLatch(1);
        var exited = new CountDownLatch(1);
        Thread worker = new Thread(() -> {
            started.countDown();
            try { blocker.await(); }
            catch (InterruptedException cancelled) { Thread.currentThread().interrupt(); }
            finally { exited.countDown(); }
        }, "interruptible-worker");
        worker.start();
        try {
            check(started.await(2, TimeUnit.SECONDS), "worker started");
            worker.interrupt();
            check(exited.await(2, TimeUnit.SECONDS), "worker cleanup");
            worker.join(2000);
            check(!worker.isAlive(), "worker termination");
        } finally {
            blocker.countDown();
        }
    }

    static void check(boolean condition, String context) {
        if (!condition) throw new AssertionError(context);
    }
}
