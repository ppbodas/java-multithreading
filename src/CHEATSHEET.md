# Java Multithreading — Interview Cheat Sheet

---

## 1. Creating Threads

```java
// Way 1: Extend Thread (rare)
class MyThread extends Thread {
    public void run() { /* work */ }
}
new MyThread().start();

// Way 2: Runnable (most common)
new Thread(() -> { /* work */ }).start();

// Way 3: Callable (when you need a return value)
FutureTask<String> ft = new FutureTask<>(() -> "result");
new Thread(ft).start();
String result = ft.get();  // blocks until done
```

> `start()` creates a new thread. `run()` just calls the method on the current thread — never call `run()` directly.

---

## 2. The Synchronization Toolkit

| Tool | Use when | Template |
|---|---|---|
| `synchronized` | Multi-step logic, multiple variables | `synchronized (this) { ... }` |
| `AtomicInteger` | Single counter or flag | `count.incrementAndGet()` |
| `ReentrantLock` | Need `tryLock`, timeout, or multiple conditions | `lock.lock(); try{} finally{ lock.unlock(); }` |
| `volatile` | One thread writes, others only read a flag | `private volatile boolean running` |

### Decision rule
```
Single variable?          → AtomicInteger / AtomicBoolean
Multi-step logic?         → synchronized  (default)
Need tryLock / Condition? → ReentrantLock
Just a stop flag?         → volatile
```

### ReentrantLock template (memorize this)
```java
private final ReentrantLock lock = new ReentrantLock();

lock.lock();
try {
    // critical section
} finally {
    lock.unlock();  // ALWAYS in finally
}
```

---

## 3. The 3 Problem Types

### Type 1 — CORRECTNESS
> Shared state updated by multiple threads simultaneously

**Pattern A — Read-Modify-Write** (`count++` is 3 steps, not 1)
```java
// BROKEN
int count = 0;
count++;  // read → add → write, thread can sneak in between

// FIXED
AtomicInteger count = new AtomicInteger(0);
count.incrementAndGet();
```

**Pattern B — Check-Then-Act** (gap between check and action)
```java
// BROKEN
if (balance >= amount) {      // CHECK
    balance -= amount;        // ACT  ← another thread can run between these two
}

// FIXED — lock covers BOTH check and act
lock.lock();
try {
    if (balance >= amount) {
        balance -= amount;
    }
} finally { lock.unlock(); }
```

---

### Type 2 — COORDINATION
> Threads need to hand off work or wait for each other

**Use `BlockingQueue` — it handles all waiting internally**
```java
BlockingQueue<Task> queue = new ArrayBlockingQueue<>(100);

// Producer thread
queue.put(task);      // blocks if full, waits for space

// Consumer thread
Task t = queue.take(); // blocks if empty, waits for item
```

**If you need manual control — `wait/notify`**
```java
// ALWAYS: synchronized + while loop (not if)
synchronized (lock) {
    while (buffer.isEmpty()) {   // while, not if — guards spurious wakeups
        lock.wait();
    }
    // consume
    lock.notifyAll();
}
```

**Two separate wait conditions — `ReentrantLock + Condition`**
```java
ReentrantLock lock      = new ReentrantLock();
Condition notFull       = lock.newCondition();  // producers wait here
Condition notEmpty      = lock.newCondition();  // consumers wait here

// producer
lock.lock(); try {
    while (buffer.full())  notFull.await();
    buffer.add(item);
    notEmpty.signal();     // wake one consumer
} finally { lock.unlock(); }

// consumer
lock.lock(); try {
    while (buffer.empty()) notEmpty.await();
    buffer.poll();
    notFull.signal();      // wake one producer
} finally { lock.unlock(); }
```

---

### Type 3 — SCARCITY
> N threads competing for M slots (M < N)

**`Semaphore(M)` — at most M threads inside at once**
```java
Semaphore sem = new Semaphore(3);  // 3 permits

sem.acquire();   // blocks if no permits left
try {
    // at most 3 threads here simultaneously
} finally {
    sem.release();  // ALWAYS in finally
}
```

**Connection Pool — reuse fixed set of objects**
```java
BlockingQueue<Connection> pool = new ArrayBlockingQueue<>(10);
// pre-fill: for (int i=0; i<10; i++) pool.add(new Connection());

Connection c = pool.take();    // blocks until one is free
try {
    // use connection
} finally {
    pool.put(c);               // return it
}
```

**Rate Limiter — N operations per second**
```java
// Semaphore starts at 0; refiller thread adds tokens at fixed rate
Semaphore tokens = new Semaphore(0);
// refiller: Thread.sleep(1000/rate);  tokens.release();

tokens.acquire();  // blocks until a token is available
doWork();
```

---

## 4. Quick Diagnosis Card

```
See "shared counter / shared variable being updated"?
  → CORRECTNESS  →  AtomicInteger or synchronized

See "thread waits for something to be ready / producer-consumer"?
  → COORDINATION  →  BlockingQueue (default), Condition (if two wait sets needed)

See "limited resource / max N concurrent / connection pool / rate limit"?
  → SCARCITY  →  Semaphore
```

---

## 5. Traps to Avoid

| Trap | What goes wrong | Fix |
|---|---|---|
| `if` instead of `while` before `wait()` | Spurious wakeup resumes thread incorrectly | Always `while` |
| `wait()` outside `synchronized` | `IllegalMonitorStateException` at runtime | Always inside `synchronized` |
| Lock not released on exception | Deadlock — all other threads freeze | Always `unlock()` in `finally` |
| `volatile int x; x++` | `volatile` doesn't make `++` atomic | Use `AtomicInteger` |
| Calling `run()` instead of `start()` | No new thread created | Always `start()` |
| `new Thread(ft).start()` then `ft.get()` before join | Fine — `get()` blocks anyway | `get()` is your implicit join |
