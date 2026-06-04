package practice;

/**
 * PRACTICE 2: Print FooBar Alternately
 *
 * Two threads share the same object:
 *   Thread A calls printFoo() — prints "Foo"
 *   Thread B calls printBar() — prints "Bar"
 *
 * Output must be: FooBarFooBarFooBar... exactly n times
 * Both threads start at the same time in random order.
 *
 * Type: ?
 * Tool: ?
 */
public class P02_FooBar {

    private final int n;

    int state  = 1;

    public P02_FooBar(int n) {
        this.n = n;
    }

    public synchronized void printFoo() throws InterruptedException {
        for (int i = 0; i < n; i++) {
            while (state != 1) {
                wait();
            }

            System.out.print("Foo");
            state = 2;
            notifyAll();
        }
    }

    public synchronized void printBar() throws InterruptedException {
        for (int i = 0; i < n; i++) {
            while (state != 2) {
                wait();
            }

            System.out.print("Bar");
            state = 1;
            notifyAll();
        }
    }


    // --- test harness ---
    public static void main(String[] args) throws InterruptedException {
        for (int run = 0; run < 3; run++) {
            P02_FooBar obj = new P02_FooBar(4);

            Thread tFoo = new Thread(() -> { try { obj.printFoo(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } });
            Thread tBar = new Thread(() -> { try { obj.printBar(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } });

            // start in reverse order — Bar starts before Foo
            tBar.start(); tFoo.start();
            tFoo.join();  tBar.join();
            System.out.println();  // newline between runs
        }
        // expected output (3 runs):
        // FooBarFooBarFooBarFooBar
        // FooBarFooBarFooBarFooBar
        // FooBarFooBarFooBarFooBar
    }
}
