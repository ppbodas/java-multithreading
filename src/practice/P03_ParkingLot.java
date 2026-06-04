package practice;

import java.util.concurrent.Semaphore;

/**
 * PRACTICE 3: Parking Lot
 *
 * A parking lot has 3 spaces. 7 cars arrive simultaneously.
 * Each car parks for a random duration (100–400ms) then leaves.
 *
 * Rules:
 *   - At most 3 cars parked at the same time
 *   - A car that finds no space must WAIT until one frees up
 *   - Print when each car enters and exits, and how many spaces are left
 *
 * Type: ?
 * Tool: ?
 */
public class P03_ParkingLot {

    private final int capacity;
    Semaphore permits;


    public P03_ParkingLot(int capacity) {
        this.capacity = capacity;
        permits = new Semaphore(capacity);
        // TODO: initialize it
    }

    public void park(String carName) throws InterruptedException {
        permits.acquire();

        System.out.println(carName + " PARKED    | spaces left: " + availableSpaces());
        Thread.sleep(100 + (long)(Math.random() * 300)); // simulate parking duration

        permits.release();

        System.out.println(carName + " LEFT      | spaces left: " + availableSpaces());
    }

    public int availableSpaces() {
        return permits.availablePermits();
    }


    // --- test harness ---
    public static void main(String[] args) throws InterruptedException {
        P03_ParkingLot lot = new P03_ParkingLot(3);

        Thread[] cars = new Thread[7];
        for (int i = 0; i < 7; i++) {
            final String name = "Car-" + (i + 1);
            cars[i] = new Thread(() -> {
                try { lot.park(name); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            });
        }

        for (Thread car : cars) car.start();
        for (Thread car : cars) car.join();

        System.out.println("Lot empty. Spaces: " + lot.availableSpaces());
    }
}
