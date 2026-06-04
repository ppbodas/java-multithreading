package phase1_fundamentals;

import java.util.concurrent.Semaphore;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * TOPIC 5: Scarcity Problems
 *
 * PROBLEM TYPE: N threads competing for a limited resource (M slots, where M < N).
 *
 * The tool: Semaphore
 *   - Holds a count of "permits"
 *   - acquire() — takes a permit (blocks if none available)
 *   - release() — returns a permit (wakes a waiting thread)
 *
 * Think of it as a parking lot with M spaces:
 *   Car arrives → acquire() → park (if space available, else wait)
 *   Car leaves  → release() → space opens up
 *
 * Three patterns:
 *   A. Resource limiter   — cap how many threads do something simultaneously
 *   B. Connection pool    — reuse a fixed set of expensive objects (DB connections, sockets)
 *   C. Rate limiter       — cap how many operations happen per second
 */
public class T05_Scarcity {

    // ==========================================================================
    // PATTERN A: Resource Limiter
    // ==========================================================================
    // Problem: 20 threads want to call an external API, but the API allows max 5 concurrent calls.
    // Semaphore(5) = 5 permits = at most 5 threads inside at once.

    static class ApiClient {
        private final Semaphore semaphore;
        private final AtomicInteger activeCount = new AtomicInteger(0);

        ApiClient(int maxConcurrent) {
            this.semaphore = new Semaphore(maxConcurrent);
        }

        public void callApi(String threadName) throws InterruptedException {
            semaphore.acquire();                          // blocks if no permits left
            try {
                int active = activeCount.incrementAndGet();
                System.out.println(threadName + " calling API  | concurrent: " + active);
                Thread.sleep(200);                        // simulate API latency
                active = activeCount.decrementAndGet();
                System.out.println(threadName + " done         | concurrent: " + active);
            } finally {
                semaphore.release();                      // ALWAYS in finally
            }
        }
    }


    // ==========================================================================
    // PATTERN B: Connection Pool
    // ==========================================================================
    // Problem: DB connections are expensive to create. Pre-create N of them,
    // hand them out to threads, return them when done.
    //
    // BlockingQueue is the right backing structure:
    //   - take()  → get a connection (blocks if pool empty)
    //   - put()   → return a connection (never blocks, pool never overfills)

    static class Connection {
        private final int id;
        Connection(int id) { this.id = id; }
        public String toString() { return "Connection-" + id; }
    }

    static class ConnectionPool {
        private final BlockingQueue<Connection> pool;

        ConnectionPool(int size) {
            pool = new ArrayBlockingQueue<>(size);
            for (int i = 1; i <= size; i++) {
                pool.add(new Connection(i));   // pre-populate
            }
        }

        public Connection acquire() throws InterruptedException {
            return pool.take();    // blocks until a connection is available
        }

        public void release(Connection c) throws InterruptedException {
            pool.put(c);           // returns it — never blocks (pool can't exceed capacity)
        }

        public int available() { return pool.size(); }
    }


    // ==========================================================================
    // PATTERN C: Rate Limiter (Token Bucket)
    // ==========================================================================
    // Problem: allow at most N operations per second.
    //
    // Token bucket approach:
    //   - A bucket holds up to `capacity` tokens
    //   - A refiller thread adds tokens at a fixed rate
    //   - Each operation consumes one token (acquire)
    //   - If no tokens left, caller blocks until one is added
    //
    // Semaphore models this perfectly:
    //   - permits = tokens
    //   - acquire() = consume a token
    //   - release() = add a token (done by the refiller)

    static class RateLimiter {
        private final Semaphore tokens;
        private final int ratePerSecond;
        private volatile boolean running = true;

        RateLimiter(int ratePerSecond) {
            this.ratePerSecond = ratePerSecond;
            this.tokens = new Semaphore(0);   // start empty

            // Refiller thread: adds tokens at the configured rate
            Thread refiller = new Thread(() -> {
                while (running) {
                    try {
                        Thread.sleep(1000 / ratePerSecond);   // e.g. 5/s → sleep 200ms
                        tokens.release();                      // add one token
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            });
            refiller.setDaemon(true);   // don't block JVM shutdown
            refiller.start();
        }

        // Blocks until a token is available, then consumes it
        public void acquire() throws InterruptedException {
            tokens.acquire();
        }

        public void stop() { running = false; }
    }


    // ==========================================================================
    // DEMO
    // ==========================================================================
    public static void main(String[] args) throws InterruptedException {

        // --- Pattern A: Resource Limiter ---
        System.out.println("=== Pattern A: Resource Limiter (max 3 concurrent) ===");
        ApiClient client = new ApiClient(3);
        Thread[] threads = new Thread[8];
        for (int i = 0; i < 8; i++) {
            final String name = "T" + i;
            threads[i] = new Thread(() -> {
                try { client.callApi(name); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            });
        }
        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();

        // --- Pattern B: Connection Pool ---
        System.out.println("\n=== Pattern B: Connection Pool (3 connections, 6 threads) ===");
        ConnectionPool pool = new ConnectionPool(3);
        Thread[] dbThreads = new Thread[6];
        for (int i = 0; i < 6; i++) {
            final String name = "Worker-" + i;
            dbThreads[i] = new Thread(() -> {
                try {
                    Connection c = pool.acquire();
                    System.out.println(name + " acquired " + c + "  | available: " + pool.available());
                    Thread.sleep(150);                     // simulate DB work
                    pool.release(c);
                    System.out.println(name + " released " + c + "  | available: " + pool.available());
                } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            });
        }
        for (Thread t : dbThreads) t.start();
        for (Thread t : dbThreads) t.join();

        // --- Pattern C: Rate Limiter ---
        System.out.println("\n=== Pattern C: Rate Limiter (5 ops/sec, 8 requests) ===");
        RateLimiter limiter = new RateLimiter(5);
        long start = System.currentTimeMillis();
        for (int i = 0; i < 8; i++) {
            limiter.acquire();
            System.out.println("Request " + i + " at " + (System.currentTimeMillis() - start) + "ms");
        }
        limiter.stop();
    }
}
