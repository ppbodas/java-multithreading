package phase1_fundamentals;

import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * TOPIC 4: Coordination Problems
 *
 * PROBLEM TYPE: Threads need to happen in order, or hand off work to each other.
 *
 * Three patterns, each building on the last:
 *   A. wait/notify         — built-in, lowest level, verbose
 *   B. ReentrantLock + Condition — same idea, cleaner with multiple wait conditions
 *   C. BlockingQueue       — highest level, hides all the plumbing (use this in interviews)
 *
 * The canonical example for all three: Producer-Consumer
 *   Producer makes items → puts into shared buffer
 *   Consumer takes items ← from shared buffer
 *
 *   Rules:
 *     - Consumer must WAIT if buffer is empty
 *     - Producer must WAIT if buffer is full
 */
public class T04_Coordination {

    // ==========================================================================
    // PATTERN A: wait() / notify() — the manual way
    // ==========================================================================
    // Rules you MUST follow (or you get bugs / exceptions):
    //   1. wait() and notify() must be called inside a synchronized block on the SAME object
    //   2. Always call wait() inside a WHILE loop, not an if — guards against spurious wakeups
    //   3. notifyAll() is safer than notify() when multiple threads may be waiting

    static class WaitNotifyBuffer {
        private final Queue<Integer> buffer = new LinkedList<>();
        private final int capacity;

        WaitNotifyBuffer(int capacity) { this.capacity = capacity; }

        // Called by Producer
        public synchronized void produce(int item) throws InterruptedException {
            while (buffer.size() == capacity) {   // buffer full — wait
                wait();                            // releases lock, suspends this thread
            }
            buffer.add(item);
            System.out.println("[wait/notify] Produced: " + item + "  buffer size: " + buffer.size());
            notifyAll();                           // wake up any waiting consumers
        }

        // Called by Consumer
        public synchronized int consume() throws InterruptedException {
            while (buffer.isEmpty()) {             // buffer empty — wait
                wait();                            // releases lock, suspends this thread
            }
            int item = buffer.poll();
            System.out.println("[wait/notify] Consumed: " + item + "  buffer size: " + buffer.size());
            notifyAll();                           // wake up any waiting producers
            return item;
        }
    }


    // ==========================================================================
    // PATTERN B: ReentrantLock + Condition
    // ==========================================================================
    // Advantage over wait/notify: TWO separate conditions (notFull, notEmpty).
    // With wait/notify you have one condition queue and wake everyone up (notifyAll).
    // With Condition you can signal only the right set of threads.

    static class ConditionBuffer {
        private final Queue<Integer> buffer = new LinkedList<>();
        private final int capacity;
        private final ReentrantLock lock     = new ReentrantLock();
        private final Condition notFull      = lock.newCondition(); // producers wait here
        private final Condition notEmpty     = lock.newCondition(); // consumers wait here

        ConditionBuffer(int capacity) { this.capacity = capacity; }

        public void produce(int item) throws InterruptedException {
            lock.lock();
            try {
                while (buffer.size() == capacity) {
                    notFull.await();               // producer waits on notFull condition
                }
                buffer.add(item);
                System.out.println("[Condition]   Produced: " + item + "  buffer size: " + buffer.size());
                notEmpty.signal();                 // wake ONE waiting consumer (not all)
            } finally {
                lock.unlock();
            }
        }

        public int consume() throws InterruptedException {
            lock.lock();
            try {
                while (buffer.isEmpty()) {
                    notEmpty.await();              // consumer waits on notEmpty condition
                }
                int item = buffer.poll();
                System.out.println("[Condition]   Consumed: " + item + "  buffer size: " + buffer.size());
                notFull.signal();                  // wake ONE waiting producer
                return item;
            } finally {
                lock.unlock();
            }
        }
    }


    // ==========================================================================
    // PATTERN C: BlockingQueue — the right tool for interviews
    // ==========================================================================
    // BlockingQueue is a thread-safe queue that handles all waiting internally.
    //   put(item)  — blocks if full, waits until space is available
    //   take()     — blocks if empty, waits until an item is available
    //
    // Implementations:
    //   ArrayBlockingQueue(n)   — bounded, backed by array (use this most often)
    //   LinkedBlockingQueue()   — unbounded (careful: can grow forever)
    //   SynchronousQueue        — zero capacity, every put() waits for a take()

    static class BlockingQueueDemo {
        private final BlockingQueue<Integer> queue;

        BlockingQueueDemo(int capacity) {
            this.queue = new ArrayBlockingQueue<>(capacity);
        }

        public void produce(int item) throws InterruptedException {
            queue.put(item);   // blocks if full
            System.out.println("[BlockingQueue] Produced: " + item + "  size: " + queue.size());
        }

        public int consume() throws InterruptedException {
            int item = queue.take();   // blocks if empty
            System.out.println("[BlockingQueue] Consumed: " + item + "  size: " + queue.size());
            return item;
        }
    }


    // ==========================================================================
    // DEMO
    // ==========================================================================
    public static void main(String[] args) throws InterruptedException {

        System.out.println("=== Pattern A: wait/notify ===");
        runDemo(new WaitNotifyBuffer(3));

        System.out.println("\n=== Pattern B: ReentrantLock + Condition ===");
        runConditionDemo(new ConditionBuffer(3));

        System.out.println("\n=== Pattern C: BlockingQueue ===");
        runBlockingQueueDemo(new BlockingQueueDemo(3));
    }

    static void runDemo(WaitNotifyBuffer buf) throws InterruptedException {
        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 5; i++) buf.produce(i);
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });
        Thread consumer = new Thread(() -> {
            try {
                for (int i = 0; i < 5; i++) buf.consume();
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });
        producer.start(); consumer.start();
        producer.join();  consumer.join();
    }

    static void runConditionDemo(ConditionBuffer buf) throws InterruptedException {
        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 5; i++) buf.produce(i);
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });
        Thread consumer = new Thread(() -> {
            try {
                for (int i = 0; i < 5; i++) buf.consume();
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });
        producer.start(); consumer.start();
        producer.join();  consumer.join();
    }

    static void runBlockingQueueDemo(BlockingQueueDemo buf) throws InterruptedException {
        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 5; i++) buf.produce(i);
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });
        Thread consumer = new Thread(() -> {
            try {
                for (int i = 0; i < 5; i++) buf.consume();
            } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });
        producer.start(); consumer.start();
        producer.join();  consumer.join();
    }
}
