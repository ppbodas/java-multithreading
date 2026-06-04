package practice;


/**
 * PRACTICE 1: Print in Order
 *
 * Three threads call printFirst(), printSecond(), printThird() in random order.
 * Guarantee output is always: first → second → third
 *
 * Type: Coordination
 * Tool: wait / notify
 */
public class P01_PrintInOrder {

    // TODO: add a field to track which step we're on (1, 2, or 3)
    int state = 1;


    public synchronized void printFirst() throws InterruptedException {
        // Take lock and change state.
        while (state != 1) {
            wait();
        }

        System.out.println("first");
        state = 2;
        notifyAll();
    }

    public synchronized void printSecond() throws InterruptedException {
        // TODO: wait until it's your turn, then print, then advance step, then notify
        while (state != 2) {
            wait();
        }

        System.out.println("second");
        state = 3;
        notifyAll();
    }

    public synchronized void printThird() throws InterruptedException {
        // TODO: wait until it's your turn, then print, then advance step, then notify
        while (state != 3) {
            wait();
        }

        System.out.println("third");
        state = 4;
        notifyAll();
    }



    // --- test harness — do not modify ---
    public static void main(String[] args) throws InterruptedException {
        for (int run = 0; run < 5; run++) {
            P01_PrintInOrder obj = new P01_PrintInOrder();

            // Start threads in reverse order — solution must still print first→second→third
            Thread tC = new Thread(() -> { try { obj.printThird();  } catch (InterruptedException e) { Thread.currentThread().interrupt(); } });
            Thread tB = new Thread(() -> { try { obj.printSecond(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } });
            Thread tA = new Thread(() -> { try { obj.printFirst();  } catch (InterruptedException e) { Thread.currentThread().interrupt(); } });

            tC.start(); tB.start(); tA.start();
            tA.join();  tB.join();  tC.join();
            System.out.println("---");
        }
    }
}
