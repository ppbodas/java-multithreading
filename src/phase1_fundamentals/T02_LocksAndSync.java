package phase1_fundamentals;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/**
 * TOPIC 2: The Synchronization Toolkit
 *
 * Four tools, in order of reach-for-first:
 *
 *   1. synchronized  — simplest, built into Java, covers 90% of cases
 *   2. volatile      — visibility only, no atomicity — narrow use case
 *   3. ReentrantLock — like synchronized but with extra features (tryLock, fairness, Condition)
 *   4. AtomicInteger — single-variable lock-free operations (counters, flags)
 *
 * DECISION RULE for interviews:
 *   Single variable being incremented/checked?  → Atomic
 *   Multiple variables or multi-step logic?      → synchronized or ReentrantLock
 *   Just need visibility across threads?         → volatile
 *   Need tryLock / multiple conditions?          → ReentrantLock
 */
public class T02_LocksAndSync {

    // ==========================================================================
    // 1. SYNCHRONIZED
    // ==========================================================================
    // The lock used is the object's intrinsic monitor (every Java object has one).
    // Only one thread can hold it at a time.

    static class SynchronizedCounter {
        private int count = 0;

        // Option A: synchronized method — locks on `this`
        public synchronized void increment() {
            count++; // count++ is NOT atomic: it's read → add → write (3 steps)
        }

        // Option B: synchronized block — locks on `this`, same effect here
        // Prefer blocks when you want to lock only part of a method (finer granularity)
        public void decrement() {
            synchronized (this) {
                count--;
            }
        }

        // Reader also needs synchronization — otherwise it may see a stale value
        public synchronized int get() {
            return count;
        }
    }


    // ==========================================================================
    // 2. VOLATILE
    // ==========================================================================
    // Guarantees VISIBILITY: writes by one thread are immediately visible to others.
    // Does NOT guarantee atomicity — volatile int x; x++ is still 3 steps.
    //
    // Classic valid use case: a stop flag checked by one thread, set by another.

    static class VolatileStopFlag {
        private volatile boolean running = true; // without volatile, the reader thread
                                                 // might cache `running` and never see the update

        public void stop() {
            running = false; // written by one thread
        }

        public void doWork() {
            while (running) { // read by another thread
                // do something
            }
            System.out.println("Worker stopped.");
        }
    }


    // ==========================================================================
    // 3. REENTRANTLOCK
    // ==========================================================================
    // Explicit lock — you call lock() and MUST call unlock() (use try/finally).
    //
    // Extra features over synchronized:
    //   - tryLock()            — attempt without blocking, return false if unavailable
    //   - tryLock(timeout)     — wait up to N ms
    //   - lockInterruptibly()  — can be interrupted while waiting
    //   - fairness flag        — longest-waiting thread gets lock first
    //   - multiple Conditions  — covered in T04_Coordination

    static class ReentrantLockCounter {
        private int count = 0;
        private final ReentrantLock lock = new ReentrantLock();

        public void increment() {
            lock.lock();
            try {
                count++;
            } finally {
                lock.unlock(); // ALWAYS in finally — even if an exception is thrown
            }
        }

        // tryLock: useful when you'd rather skip than wait (e.g. logging, metrics)
        public boolean tryIncrement() {
            if (lock.tryLock()) {
                try {
                    count++;
                    return true;
                } finally {
                    lock.unlock();
                }
            }
            return false; // didn't get the lock, moved on
        }

        public int get() {
            lock.lock();
            try {
                return count;
            } finally {
                lock.unlock();
            }
        }
    }


    // ==========================================================================
    // 4. ATOMICINTEGER
    // ==========================================================================
    // Uses CPU-level Compare-And-Swap (CAS) — no locking, no blocking.
    // Best for: counters, sequence generators, flags.
    // NOT suitable for multi-variable invariants (use a lock for that).

    static class AtomicCounter {
        private final AtomicInteger count = new AtomicInteger(0);

        public void increment() {
            count.incrementAndGet(); // atomic read-modify-write in one instruction
        }

        public int get() {
            return count.get();
        }

        // compareAndSet: only update if current value matches expected
        // This is the building block CAS operation
        public boolean resetIfZero() {
            return count.compareAndSet(0, -1); // if count==0, set to -1; else do nothing
        }
    }


    // ==========================================================================
    // DEMO: all four under concurrent load
    // ==========================================================================
    public static void main(String[] args) throws InterruptedException {
        final int THREADS = 10;
        final int INCREMENTS_PER_THREAD = 1000;

        SynchronizedCounter syncCounter = new SynchronizedCounter();
        ReentrantLockCounter rlCounter  = new ReentrantLockCounter();
        AtomicCounter        atomCounter = new AtomicCounter();

        Thread[] threads = new Thread[THREADS];

        // --- synchronized ---
        for (int i = 0; i < THREADS; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < INCREMENTS_PER_THREAD; j++) syncCounter.increment();
            });
        }
        runAndJoin(threads);
        System.out.println("synchronized  final count: " + syncCounter.get()
                + "  (expected: " + (THREADS * INCREMENTS_PER_THREAD) + ")");

        // --- ReentrantLock ---
        for (int i = 0; i < THREADS; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < INCREMENTS_PER_THREAD; j++) rlCounter.increment();
            });
        }
        runAndJoin(threads);
        System.out.println("ReentrantLock final count: " + rlCounter.get()
                + "  (expected: " + (THREADS * INCREMENTS_PER_THREAD) + ")");

        // --- AtomicInteger ---
        for (int i = 0; i < THREADS; i++) {
            threads[i] = new Thread(() -> {
                for (int j = 0; j < INCREMENTS_PER_THREAD; j++) atomCounter.increment();
            });
        }
        runAndJoin(threads);
        System.out.println("AtomicInteger final count: " + atomCounter.get()
                + "  (expected: " + (THREADS * INCREMENTS_PER_THREAD) + ")");
    }

    static void runAndJoin(Thread[] threads) throws InterruptedException {
        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();
    }
}
