package phase1_fundamentals;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;


/**
 * TOPIC 1: Three Ways to Create a Thread
 *
 * Way 1 — Extend Thread
 * Way 2 — Implement Runnable  (preferred for most cases)
 * Way 3 — Implement Callable  (use when you need a return value or to throw checked exceptions)
 *
 * KEY DISTINCTION:
 *   Runnable  → no return value, cannot throw checked exceptions
 *   Callable  → has return value, CAN throw checked exceptions
 */
public class T01_ThreadCreation {

    // -------------------------------------------------------------------------
    // WAY 1: Extend Thread
    // Use when: you want to override other Thread methods too (rare).
    // Downside: Java is single-inheritance — you can't extend anything else.
    // -------------------------------------------------------------------------
    static class MyThread extends Thread {
        private final String taskName;

        MyThread(String taskName) {
            this.taskName = taskName;
        }

        @Override
        public void run() {
            System.out.println("[Way 1] Running: " + taskName
                    + " on thread: " + Thread.currentThread().getName());
        }
    }

    // -------------------------------------------------------------------------
    // WAY 2: Implement Runnable
    // Use when: task logic is separate from thread mechanics (almost always).
    // Can also use a lambda: () -> { ... }
    // -------------------------------------------------------------------------
    static class MyRunnable implements Runnable {
        private final String taskName;

        MyRunnable(String taskName) {
            this.taskName = taskName;
        }

        @Override
        public void run() {
            System.out.println("[Way 2] Running: " + taskName
                    + " on thread: " + Thread.currentThread().getName());
        }
    }

    // -------------------------------------------------------------------------
    // WAY 3: Implement Callable<V>
    // Use when: you need a result back, or need to throw a checked exception.
    // Callable cannot be passed directly to Thread — wrap it in FutureTask first.
    // FutureTask implements both Runnable and Future, bridging the gap.
    // -------------------------------------------------------------------------
    static class MyCallable implements Callable<String> {
        private final int input;

        MyCallable(int input) {
            this.input = input;
        }

        @Override
        public String call() throws Exception {
            System.out.println("[Way 3] Computing on thread: " + Thread.currentThread().getName());
            Thread.sleep(100); // simulate work
            return "Result of " + input + " * 2 = " + (input * 2);
        }
    }

    public static void main(String[] args) throws InterruptedException, ExecutionException {

        // --- Way 1: Thread subclass ---
        MyThread t1 = new MyThread("Task-A");
        t1.start(); // start() creates the OS thread and calls run() on it
        // NEVER call run() directly — that executes on the current thread, no new thread is created

        // --- Way 2a: Runnable via class ---
        Thread t2 = new Thread(new MyRunnable("Task-B"));
        t2.start();

        // --- Way 2b: Runnable via lambda (most common in real code) ---
        Thread t3 = new Thread(() -> {
            System.out.println("[Way 2 lambda] Running on thread: " + Thread.currentThread().getName());
        });
        t3.start();

        // --- Way 3: Callable wrapped in FutureTask ---
        MyCallable callable = new MyCallable(21);
        FutureTask<String> futureTask = new FutureTask<>(callable);
        Thread t4 = new Thread(futureTask);
        t4.start();

        var t =  new Thread(() -> {
            System.out.println("Newly added thread");
        });
        t.start();

        t.join();

        // futureTask.get() BLOCKS the current thread until t4 finishes and returns the result
        String result = futureTask.get();
        System.out.println("[Way 3] Got result: " + result);

        // Wait for all threads to finish before main exits
        t1.join();
        t2.join();
        t3.join();
        t4.join();

        System.out.println("\nAll threads finished.");
    }
}
