package laundry;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Concurrent smart-laundry simulation.
 * Run with no arguments for normal mode, or pass "congestion" for bonus mode.
 */
public class LaundrySimulation {
    public static final int CUSTOMER_COUNT = 50;
    public static final int WASHER_COUNT = 6;
    public static final int DRYER_COUNT = 4;
    public static final int KIOSK_COUNT = 2;

    public interface Listener {
        default void onLog(String message) { }
        default void onResourceChanged(String resourceType, int resourceId, String state) { }
        default void onStatsChanged(Stats stats) { }
        default void onCompleted(Stats stats) { }
    }

    public static final class Stats {
        public final int customersServed;
        public final int totalCustomers;
        public final int activeWashers;
        public final int activeDryers;
        public final int maxConcurrentWashers;
        public final int maxConcurrentDryers;
        public final int paymentQueue;
        public final double averageCustomerTimeSeconds;
        public final double elapsedSeconds;

        private Stats(int served, int total, int activeW, int activeD, int maxW,
                      int maxD, int queue, long totalCustomerMillis, long elapsedMillis) {
            customersServed = served;
            totalCustomers = total;
            activeWashers = activeW;
            activeDryers = activeD;
            maxConcurrentWashers = maxW;
            maxConcurrentDryers = maxD;
            paymentQueue = queue;
            averageCustomerTimeSeconds = served == 0 ? 0.0 : totalCustomerMillis / 1000.0 / served;
            elapsedSeconds = elapsedMillis / 1000.0;
        }
    }

    private final Listener listener;
    private final boolean congestionMode;
    private final long simulationStartMillis = System.currentTimeMillis();

    private final AtomicInteger served = new AtomicInteger();
    private final AtomicInteger activeWashers = new AtomicInteger();
    private final AtomicInteger activeDryers = new AtomicInteger();
    private final AtomicInteger maxWashers = new AtomicInteger();
    private final AtomicInteger maxDryers = new AtomicInteger();
    private final AtomicInteger paymentQueue = new AtomicInteger();
    private final AtomicLong totalCustomerMillis = new AtomicLong();
    private final AtomicBoolean ownerCalled = new AtomicBoolean(false);

    private final ResourcePool washers;
    private final ResourcePool dryers;
    private final ResourcePool kiosks;

    public LaundrySimulation(boolean congestionMode, Listener listener) {
        this.congestionMode = congestionMode;
        this.listener = listener == null ? new Listener() { } : listener;
        washers = new ResourcePool("WASHER", WASHER_COUNT, WASHER_COUNT);
        dryers = new ResourcePool("DRYER", DRYER_COUNT, DRYER_COUNT);
        kiosks = new ResourcePool("KIOSK", KIOSK_COUNT, congestionMode ? 0 : KIOSK_COUNT);
        if (congestionMode) {
            for (int id = 1; id <= KIOSK_COUNT; id++) {
                resourceChanged("KIOSK", id, "UNAVAILABLE");
            }
        }
    }

    public void runSimulation() {
        log("============================================================");
        log("SMART LAUNDRY FACILITY SIMULATION");
        log("Mode: " + (congestionMode ? "CONGESTION / OWNER CALLOUT" : "NORMAL"));
        log("Customers: " + CUSTOMER_COUNT + " | Washers: " + WASHER_COUNT
                + " | Dryers: " + DRYER_COUNT + " | Payment kiosks: " + KIOSK_COUNT);
        log("============================================================");
        publishStats();

        Thread[] customers = new Thread[CUSTOMER_COUNT];

for (int i = 0; i < CUSTOMER_COUNT; i++) {
    final int customerId = i + 1;

    customers[i] = new Thread(
            () -> serveCustomer(customerId),
            "Customer-" + customerId
    );

    customers[i].start();

    // Random interval between customer arrivals
    if (i < CUSTOMER_COUNT - 1) {
        try {
            sleepSeconds(randomInt(0, 3));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log("Customer arrival process interrupted.");
            break;
        }
    }
}

        for (Thread customer : customers) {
            try {
                customer.join();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                log("Simulation interrupted while waiting for customers.");
                break;
            }
        }

        log("------------------------------------------------------------");
        log("SIMULATION COMPLETED");
        log("Customers served: " + served.get() + "/" + CUSTOMER_COUNT);
        log("Average customer time: " + String.format("%.2f", averageTime()) + " seconds");
        log("Maximum concurrent washers: " + maxWashers.get());
        log("Maximum concurrent dryers: " + maxDryers.get());
        log("Total simulation time: " + String.format("%.2f", elapsedTime()) + " seconds");
        log("------------------------------------------------------------");
        Stats finalStats = snapshot();
        listener.onCompleted(finalStats);
    }

    private void serveCustomer(int customerId) {
        long customerStart = System.currentTimeMillis();
        try {
           log("Customer " + customerId + " arrived at the facility.");

            useMachine(washers, "WASHER", customerId, 4, 6, true);
            useMachine(dryers, "DRYER", customerId, 3, 5, false);
            makePayment(customerId);

            long duration = System.currentTimeMillis() - customerStart;
            totalCustomerMillis.addAndGet(duration);
            int completed = served.incrementAndGet();
            log("Customer " + customerId + " completed the laundry process. (" + completed + "/" + CUSTOMER_COUNT + ")");
            publishStats();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log("Customer " + customerId + " was interrupted.");
        }
    }

    private void useMachine(ResourcePool pool, String type, int customerId,
                            int minSeconds, int maxSeconds, boolean canFail) throws InterruptedException {
        boolean completed = false;
        while (!completed) {
            int resourceId = pool.acquire();
            AtomicInteger active = "WASHER".equals(type) ? activeWashers : activeDryers;
            AtomicInteger maximum = "WASHER".equals(type) ? maxWashers : maxDryers;
            int nowActive = active.incrementAndGet();
            updateMaximum(maximum, nowActive);
            resourceChanged(type, resourceId, "IN USE");
            publishStats();
            try {
                log("Customer " + customerId + " started " + type.toLowerCase() + " " + resourceId + ".");
                sleepSeconds(randomInt(minSeconds, maxSeconds));
                if (canFail && randomInt(1, 100) <= 5) {
                    resourceChanged(type, resourceId, "FAILED");
                    log("WARNING: " + type + " " + resourceId + " failed while serving customer " + customerId + ". Retrying...");
                } else {
                    log("Customer " + customerId + " finished using " + type.toLowerCase() + " " + resourceId + ".");
                    completed = true;
                }
            } finally {
                active.decrementAndGet();
                pool.release(resourceId);
                resourceChanged(type, resourceId, "AVAILABLE");
                publishStats();
            }
        }
    }

    private void makePayment(int customerId) throws InterruptedException {
        boolean paid = false;
        while (!paid) {
            int waiting = paymentQueue.incrementAndGet();
            publishStats();
            if (congestionMode && waiting >= 30 && ownerCalled.compareAndSet(false, true)) {
                Thread owner = new Thread(this::callOwner, "Laundry-Owner");
                owner.setDaemon(true);
                owner.start();
            }

            int kioskId;
            try {
                kioskId = kiosks.acquire();
            } finally {
                paymentQueue.decrementAndGet();
                publishStats();
            }

            resourceChanged("KIOSK", kioskId, "IN USE");
            log("Customer " + customerId + " is paying at kiosk " + kioskId + ".");
            try {
                sleepSeconds(randomInt(1, 2));
                if (!congestionMode && randomInt(1, 100) <= 5) {
                    resourceChanged("KIOSK", kioskId, "FAILED");
                    log("WARNING: Payment kiosk " + kioskId + " failed for customer " + customerId + ". Retrying...");
                } else {
                    log("Customer " + customerId + " completed payment at kiosk " + kioskId + ".");
                    paid = true;
                }
            } finally {
                kiosks.release(kioskId);
                resourceChanged("KIOSK", kioskId, "AVAILABLE");
            }
        }
    }

    private void callOwner() {
        log("ALERT: 30 customers are waiting for payment. Calling the facility owner...");
        log("Owner is responding. Payment kiosks remain unavailable temporarily.");
        try {
            Thread.sleep(5000);
            kiosks.addPermits(KIOSK_COUNT);
            for (int id = 1; id <= KIOSK_COUNT; id++) {
                resourceChanged("KIOSK", id, "AVAILABLE");
            }
            log("Owner restored both payment kiosks. Payment queue can now proceed.");
            publishStats();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log("Owner response was interrupted.");
        }
    }

    private final class ResourcePool {
        private final Semaphore semaphore;
        private final Queue<Integer> availableIds = new ArrayDeque<>();

        ResourcePool(String type, int capacity, int initialPermits) {
            semaphore = new Semaphore(initialPermits, true);
            for (int id = 1; id <= capacity; id++) availableIds.add(id);
            for (int id = 1; id <= capacity; id++) {
                if (!("KIOSK".equals(type) && congestionMode)) {
                    resourceChanged(type, id, "AVAILABLE");
                }
            }
        }

        int acquire() throws InterruptedException {
            semaphore.acquire();
            synchronized (availableIds) {
                Integer id = availableIds.poll();
                if (id == null) {
                    semaphore.release();
                    throw new IllegalStateException("Semaphore and resource IDs became inconsistent.");
                }
                return id;
            }
        }

        void release(int id) {
            synchronized (availableIds) {
                availableIds.add(id);
            }
            semaphore.release();
        }

        void addPermits(int count) { semaphore.release(count); }
    }

    private void resourceChanged(String type, int id, String state) {
        listener.onResourceChanged(type, id, state);
    }

    private void log(String message) {
        String line = String.format("[%tT] %s", System.currentTimeMillis(), message);
        System.out.println(line);
        listener.onLog(line);
    }

    private void publishStats() { listener.onStatsChanged(snapshot()); }

    private Stats snapshot() {
        return new Stats(served.get(), CUSTOMER_COUNT, activeWashers.get(), activeDryers.get(),
                maxWashers.get(), maxDryers.get(), paymentQueue.get(), totalCustomerMillis.get(),
                System.currentTimeMillis() - simulationStartMillis);
    }

    private double averageTime() {
        int count = served.get();
        return count == 0 ? 0.0 : totalCustomerMillis.get() / 1000.0 / count;
    }

    private double elapsedTime() { return (System.currentTimeMillis() - simulationStartMillis) / 1000.0; }

    private static void updateMaximum(AtomicInteger maximum, int value) {
        int previous;
        do {
            previous = maximum.get();
            if (value <= previous) return;
        } while (!maximum.compareAndSet(previous, value));
    }

    private static int randomInt(int min, int max) {
        return ThreadLocalRandom.current().nextInt(min, max + 1);
    }

    private static void sleepSeconds(int seconds) throws InterruptedException {
        Thread.sleep(seconds * 1000L);
    }

    public static void main(String[] args) {
        boolean congestion = args.length > 0 && "congestion".equalsIgnoreCase(args[0]);
        new LaundrySimulation(congestion, null).runSimulation();
    }
}
