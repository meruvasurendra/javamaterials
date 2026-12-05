# Core Java concurrency labs

Run with JDK 21 from this directory.

```sh
java ConcurrencyLab.java
```

| Lab | What to observe |
| --- | --- |
| Bounded producer–consumer | FIFO order with a two-slot queue and interruptible shutdown |
| Concurrent word counts | Per-key merge and LongAdder converge after all workers finish |
| Opposite account transfers | A consistent lock order prevents a lock-order cycle and preserves the total |
| Parallel API aggregation | Required results combine with a fallback for an optional failure |
| Virtual-thread bulkhead | Forty tasks compete for only four downstream permits |
| Single-flight cache | A shared future avoids repeated successful loads and a failed entry can be retried |

The aggregation lab simulates remote calls. In production, set real client deadlines. The teaching cache retains successful entries indefinitely; production caches need a bounded eviction policy. The labs use latches and deadlines instead of relying on sleeps.

## Concurrent collections

```sh
java ConcurrentCollectionsLab.java
```

The program checks all 15 collection examples and the methods shared by five related interfaces. It prints a success line when all assertions pass. The website shows the source for each method next to its illustration.

## Core language and runtime mechanisms

```sh
java CoreMechanismsLab.java
```

The lab checks numeric promotion, pass-by-value, equality versus ordering, suppressed exceptions, collection snapshots, generic copying, buffer state, testable time, Unicode, stamped CAS and thread cancellation.
