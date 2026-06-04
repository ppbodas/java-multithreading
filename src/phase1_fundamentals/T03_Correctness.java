package phase1_fundamentals;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/**
 * TOPIC 3: Correctness Problems
 *
 * PROBLEM TYPE: Shared state is updated by multiple threads simultaneously.
 *
 * Two classic patterns:
 *   A. Read-Modify-Write  — e.g. count++
 *   B. Check-Then-Act     — e.g. if (!map.containsKey(k)) map.put(k, v)
 *
 * Both are UNSAFE without synchronization because each is multiple steps,
 * and another thread can sneak in between those steps.
 *
 * SOLUTIONS (pick based on T02 decision chart):
 *   - Single variable       → AtomicInteger
 *   - Multi-step / compound → synchronized or ReentrantLock
 */
public class T03_Correctness {

    static final int THREADS    = 10;
    static final int OPS        = 1000;
    static final int EXPECTED   = THREADS * OPS;

    // ==========================================================================
    // PATTERN A: Read-Modify-Write
    // ==========================================================================

    // --- BROKEN ---
    // count++ looks like one step but compiles to: read → add 1 → write back
    // Two threads can both read the same value, both add 1, both write the same result → one increment lost
    static class BrokenCounter {
        int count = 0;
        void increment() { count++; }
        int get()        { return count; }
    }

    // --- FIXED with synchronized ---
    static class SyncCounter {
        private int count = 0;
        synchronized void increment() { count++; }
        synchronized int get()        { return count; }
    }

    // --- FIXED with AtomicInteger (preferred for a single variable) ---
    static class AtomicCounter {
        private final AtomicInteger count = new AtomicInteger(0);
        void increment() { count.incrementAndGet(); }
        int  get()       { return count.get(); }
    }


    // ==========================================================================
    // PATTERN B: Check-Then-Act
    // ==========================================================================
    // The gap between the CHECK and the ACT is where another thread can interfere.
    //
    // Classic example: bank account — check balance, then withdraw
    //   Thread A checks: balance >= 100 ✓ → context switch
    //   Thread B checks: balance >= 100 ✓ → withdraws 100 → balance = 0
    //   Thread A resumes → withdraws 100 → balance = -100  ← BUG

    static class BankAccount {
        private int balance;
        private final ReentrantLock lock = new ReentrantLock();

        BankAccount(int balance) { this.balance = balance; }

        // --- BROKEN: check and act are two separate steps, not protected together ---
        boolean brokenWithdraw(int amount) {
            if (balance >= amount) {          // CHECK
                // ← another thread can run here and also pass the check
                balance -= amount;            // ACT
                return true;
            }
            return false;
        }

        // --- FIXED: lock covers both check AND act as one atomic unit ---
        boolean safeWithdraw(int amount) {
            lock.lock();
            try {
                if (balance >= amount) {      // CHECK
                    balance -= amount;        // ACT — no thread can get in between
                    return true;
                }
                return false;
            } finally {
                lock.unlock();
            }
        }

        int getBalance() {
            lock.lock();
            try { return balance; } finally { lock.unlock(); }
        }
    }


    // ==========================================================================
    // PATTERN B2: Check-Then-Act on a Map
    // ==========================================================================
    // "Put if absent" — only insert if key doesn't already exist
    // Common in caches and registries

    static class UserRegistry {
        private final Map<String, String> users = new HashMap<>();
        private final ReentrantLock lock = new ReentrantLock();

        // --- BROKEN ---
        void brokenRegister(String username, String email) {
            if (!users.containsKey(username)) {   // CHECK
                // ← another thread can also pass this check with the same username
                users.put(username, email);        // ACT — last writer wins, first is lost
            }
        }

        // --- FIXED ---
        void safeRegister(String username, String email) {
            lock.lock();
            try {
                if (!users.containsKey(username)) {
                    users.put(username, email);
                }
            } finally {
                lock.unlock();
            }
        }

        // Shortcut: ConcurrentHashMap has putIfAbsent() built in — atomic, no lock needed
        // covered in Phase 8, but good to know it exists
    }


    // ==========================================================================
    // DEMO
    // ==========================================================================
    public static void main(String[] args) throws InterruptedException {

        // --- BROKEN counter ---
        BrokenCounter broken = new BrokenCounter();
        Thread[] threads = new Thread[THREADS];
        for (int i = 0; i < THREADS; i++)
            threads[i] = new Thread(() -> { for (int j = 0; j < OPS; j++) broken.increment(); });
        runAndJoin(threads);
        System.out.println("Broken counter:   " + broken.get()
                + "  (expected " + EXPECTED + ", likely LESS due to race)");

        // --- FIXED with synchronized ---
        SyncCounter sync = new SyncCounter();
        for (int i = 0; i < THREADS; i++)
            threads[i] = new Thread(() -> { for (int j = 0; j < OPS; j++) sync.increment(); });
        runAndJoin(threads);
        System.out.println("Sync counter:     " + sync.get() + "  (expected " + EXPECTED + ")");

        // --- FIXED with AtomicInteger ---
        AtomicCounter atomic = new AtomicCounter();
        for (int i = 0; i < THREADS; i++)
            threads[i] = new Thread(() -> { for (int j = 0; j < OPS; j++) atomic.increment(); });
        runAndJoin(threads);
        System.out.println("Atomic counter:   " + atomic.get() + "  (expected " + EXPECTED + ")");

        // --- Bank account: check-then-act ---
        BankAccount account = new BankAccount(100);
        // Two threads both try to withdraw 100 — only one should succeed
        Thread t1 = new Thread(() -> {
            boolean ok = account.safeWithdraw(100);
            System.out.println("Thread 1 withdrew: " + ok);
        });
        Thread t2 = new Thread(() -> {
            boolean ok = account.safeWithdraw(100);
            System.out.println("Thread 2 withdrew: " + ok);
        });
        t1.start(); t2.start();
        t1.join();  t2.join();
        System.out.println("Final balance:    " + account.getBalance() + "  (expected 0)");
    }

    static void runAndJoin(Thread[] threads) throws InterruptedException {
        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();
    }
}
