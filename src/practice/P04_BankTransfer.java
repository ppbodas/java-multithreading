package practice;

import java.util.concurrent.locks.ReentrantLock;

/**
 * PRACTICE 4: Bank Transfer
 *
 * Multiple threads transfer money between accounts simultaneously.
 *
 * Rules:
 *   - A transfer deducts from source and adds to destination atomically
 *   - Total money across all accounts must never change (conservation)
 *   - No overdrafts — only transfer if source has enough balance
 *
 * The trap: naive locking causes DEADLOCK
 *   Thread A locks account-1, waits for account-2
 *   Thread B locks account-2, waits for account-1  ← both wait forever
 *
 * Type: ?
 * Tool: ReentrantLock (one per account)
 *
 * Hint: To avoid deadlock, always acquire locks in the same ORDER.
 *       Use account id to decide which lock to acquire first.
 */
public class P04_BankTransfer {

    static class Account {
        final int id;
        int balance;
        final ReentrantLock lock = new ReentrantLock();

        Account(int id, int balance) {
            this.id = id;
            this.balance = balance;
        }
    }

    // TODO: implement transfer
    // - Lock BOTH accounts before touching any balance
    // - Always lock the lower id account first (prevents deadlock)
    // - Check balance, transfer if sufficient, unlock both
    public static void transfer(Account from, Account to, int amount) {
        if (from.id < to.id) {
            from.lock.lock();
            to.lock.lock();
        } else {
            to.lock.lock();
            from.lock.lock();
        }
        try {
            if (from.balance > to.balance) {
                from.balance = from.balance - amount;
                to.balance = to.balance + amount;
            }

        } finally {
            from.lock.unlock();
            to.lock.unlock();
        }
    }

    static int totalBalance(Account[] accounts) {
        int total = 0;
        for (Account a : accounts) total += a.balance;
        return total;
    }


    // --- test harness ---
    public static void main(String[] args) throws InterruptedException {
        Account a1 = new Account(1, 1000);
        Account a2 = new Account(2, 1000);
        Account a3 = new Account(3, 1000);
        Account[] accounts = { a1, a2, a3 };

        int initialTotal = totalBalance(accounts);
        System.out.println("Initial total: " + initialTotal);  // 3000

        // Many threads transferring in all directions simultaneously
        Thread[] threads = new Thread[12];
        threads[0]  = new Thread(() -> transfer(a1, a2, 100));
        threads[1]  = new Thread(() -> transfer(a2, a1, 200));  // reverse of [0] — deadlock if not careful
        threads[2]  = new Thread(() -> transfer(a2, a3, 150));
        threads[3]  = new Thread(() -> transfer(a3, a2, 50));   // reverse of [2]
        threads[4]  = new Thread(() -> transfer(a1, a3, 300));
        threads[5]  = new Thread(() -> transfer(a3, a1, 75));   // reverse of [4]
        threads[6]  = new Thread(() -> transfer(a1, a2, 50));
        threads[7]  = new Thread(() -> transfer(a2, a3, 80));
        threads[8]  = new Thread(() -> transfer(a3, a1, 120));
        threads[9]  = new Thread(() -> transfer(a1, a3, 200));
        threads[10] = new Thread(() -> transfer(a2, a1, 90));
        threads[11] = new Thread(() -> transfer(a3, a2, 60));

        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();

        int finalTotal = totalBalance(accounts);
        System.out.println("Final total:   " + finalTotal);
        System.out.println("Balances — a1: " + a1.balance + "  a2: " + a2.balance + "  a3: " + a3.balance);
        System.out.println(finalTotal == initialTotal ? "PASS: money conserved" : "FAIL: money lost or created!");
    }
}
