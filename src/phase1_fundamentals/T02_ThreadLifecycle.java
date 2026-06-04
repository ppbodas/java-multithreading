package phase1_fundamentals;

/**
 * TOPIC 2: Thread Lifecycle
 *
 * A thread moves through these states (defined in Thread.State enum):
 *
 *   NEW  ──start()──▶  RUNNABLE  ──────────────────────────▶  TERMINATED
 *                          │                                       ▲
 *                          │ waiting for monitor lock              │
 *                          ▼                                       │
 *                       BLOCKED ──gets lock──▶ RUNNABLE ──────────┤
 *                                                                  │
 *                          │ wait() / join() (no timeout)          │
 *                          ▼                                       │
 *                       WAITING ──notify()/notifyAll()/join ends──▶┤
 *                                                                  │
 *                          │ sleep(n) / wait(n) / join(n)          │
 *                          ▼                                       │
 *                    TIMED_WAITING ──timeout expires──────────────▶┘
 */
public class T02_ThreadLifecycle {

    private static final Object lock = new Object();

    public static void main(String[] args) throws InterruptedException {

        // -------------------------------------------------------------------------
        // STATE 1: NEW
        // Thread object created but start() not yet called.
        // -------------------------------------------------------------------------
        Thread t = new Thread(() -> {
            try { Thread.sleep(2000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });
        System.out.println("After new Thread()     → " + t.getState()); // NEW


        // -------------------------------------------------------------------------
        // STATE 2: RUNNABLE
        // After start() — thread is either running or ready to run.
        // The JVM/OS decides when it actually gets CPU time.
        // -------------------------------------------------------------------------
        t.start();
        System.out.println("After t.start()        → " + t.getState()); // RUNNABLE (likely)


        // -------------------------------------------------------------------------
        // STATE 3: TIMED_WAITING
        // Thread called sleep(n), wait(n), or join(n) — waiting with a deadline.
        // -------------------------------------------------------------------------
        Thread.sleep(100); // give t time to reach its sleep(2000) call
        System.out.println("While t is sleeping    → " + t.getState()); // TIMED_WAITING


        // -------------------------------------------------------------------------
        // STATE 4: TERMINATED
        // run() method returned (or threw an uncaught exception).
        // -------------------------------------------------------------------------
        t.join(); // wait for t to finish
        System.out.println("After t.join()         → " + t.getState()); // TERMINATED


        // -------------------------------------------------------------------------
        // STATE 5: BLOCKED
        // Thread is trying to enter a synchronized block but another thread holds the lock.
        // -------------------------------------------------------------------------
        demonstrateBlocked();


        // -------------------------------------------------------------------------
        // STATE 6: WAITING
        // Thread called wait() (no timeout), or join() on a thread that never ends.
        // It will stay here FOREVER unless another thread calls notify()/notifyAll().
        // -------------------------------------------------------------------------
        demonstrateWaiting();
    }


    static void demonstrateBlocked() throws InterruptedException {
        // Thread "holder" grabs the lock and holds it for 2 seconds
        Thread holder = new Thread(() -> {
            synchronized (lock) {
                try { Thread.sleep(2000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
        });

        // Thread "waiter" tries to grab the same lock — will be BLOCKED
        Thread waiter = new Thread(() -> {
            synchronized (lock) {
                // will reach here only after holder releases
            }
        });

        holder.start();
        Thread.sleep(100); // ensure holder grabs the lock first
        waiter.start();
        Thread.sleep(100); // ensure waiter is trying to acquire the lock

        System.out.println("\nBLOCKED demo:");
        System.out.println("  holder state → " + holder.getState()); // TIMED_WAITING (inside sleep)
        System.out.println("  waiter state → " + waiter.getState()); // BLOCKED (waiting for lock)

        holder.join();
        waiter.join();
    }


    static void demonstrateWaiting() throws InterruptedException {
        // Thread calls wait() inside a synchronized block — enters WAITING
        Thread waiter = new Thread(() -> {
            synchronized (lock) {
                try {
                    lock.wait(); // releases the lock and waits indefinitely
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });

        waiter.start();
        Thread.sleep(100); // give waiter time to call wait()

        System.out.println("\nWAITING demo:");
        System.out.println("  waiter state → " + waiter.getState()); // WAITING

        // Wake it up so the program can exit
        synchronized (lock) {
            lock.notify();
        }
        waiter.join();
        System.out.println("  waiter state after notify → " + waiter.getState()); // TERMINATED
    }
}
