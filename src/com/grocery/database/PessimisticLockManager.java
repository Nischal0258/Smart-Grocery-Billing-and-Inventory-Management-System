package com.grocery.database;

import java.util.*;
import java.util.concurrent.*;

/**
 * Implements Pessimistic Row-Level Locking (SELECT ... FOR UPDATE)
 * with a Wait Queue and Lock Collision Detection as specified in PPT Slide 7
 * ("The Padlock Interface Timeline").
 *
 * Uses Fair Semaphores to ensure cross-thread transaction safety
 * between multiple Cashier terminals (Cashier A vs Cashier B).
 */
public class PessimisticLockManager {
    private static final PessimisticLockManager instance = new PessimisticLockManager();

    // Fair Semaphores per product row (Permit = 1)
    private final ConcurrentHashMap<String, Semaphore> rowLocks = new ConcurrentHashMap<>();

    // Tracks currently active lock holder (cashier ID)
    private final ConcurrentHashMap<String, String> activeHolders = new ConcurrentHashMap<>();

    // Tracks wait queues per product row
    private final ConcurrentHashMap<String, List<String>> waitQueues = new ConcurrentHashMap<>();

    // Event listeners for visual UI updates
    private final List<LockEventListener> listeners = new CopyOnWriteArrayList<>();

    public interface LockEventListener {
        void onLockAcquired(String productId, String cashierId);
        void onCollision(String productId, String requestingCashier, String currentHolder);
        void onWaitQueueEntered(String productId, String cashierId);
        void onLockReleased(String productId, String cashierId);
    }

    private PessimisticLockManager() {}

    public static PessimisticLockManager getInstance() {
        return instance;
    }

    public void addListener(LockEventListener listener) {
        listeners.add(listener);
    }

    public void removeListener(LockEventListener listener) {
        listeners.remove(listener);
    }

    /**
     * Acquires an exclusive pessimistic lock (Padlock) on a product record.
     * If already locked by another cashier, the requester enters the Wait Queue.
     */
    public boolean acquireLock(String productId, String cashierId, long timeoutMillis)
            throws InterruptedException {
        String pid = productId.toUpperCase();
        Semaphore sem = rowLocks.computeIfAbsent(pid, k -> new Semaphore(1, true));

        // If currently held by someone else, notify collision & queue
        String currentHolder = activeHolders.get(pid);
        if (currentHolder != null && !currentHolder.equals(cashierId)) {
            notifyCollision(pid, cashierId, currentHolder);
            waitQueues.computeIfAbsent(pid, k -> new CopyOnWriteArrayList<>()).add(cashierId);
            notifyWaitQueue(pid, cashierId);
        }

        boolean acquired = sem.tryAcquire(timeoutMillis, TimeUnit.MILLISECONDS);

        // Remove from wait queue
        List<String> queue = waitQueues.get(pid);
        if (queue != null) {
            queue.remove(cashierId);
        }

        if (acquired) {
            activeHolders.put(pid, cashierId);
            notifyAcquired(pid, cashierId);
            return true;
        }

        return false;
    }

    /**
     * Releases the pessimistic lock upon transaction commit or rollback.
     */
    public void releaseLock(String productId, String cashierId) {
        String pid = productId.toUpperCase();
        String currentHolder = activeHolders.get(pid);
        if (currentHolder != null && currentHolder.equals(cashierId)) {
            activeHolders.remove(pid);
            Semaphore sem = rowLocks.get(pid);
            if (sem != null) {
                sem.release();
            }
            notifyReleased(pid, cashierId);
        }
    }

    public boolean isLocked(String productId) {
        return activeHolders.containsKey(productId.toUpperCase());
    }

    public String getLockHolder(String productId) {
        return activeHolders.get(productId.toUpperCase());
    }

    public List<String> getWaitQueue(String productId) {
        return waitQueues.getOrDefault(productId.toUpperCase(), Collections.emptyList());
    }

    private void notifyAcquired(String productId, String cashierId) {
        for (LockEventListener l : listeners) {
            l.onLockAcquired(productId, cashierId);
        }
    }

    private void notifyCollision(String productId, String requester, String holder) {
        for (LockEventListener l : listeners) {
            l.onCollision(productId, requester, holder);
        }
    }

    private void notifyWaitQueue(String productId, String cashierId) {
        for (LockEventListener l : listeners) {
            l.onWaitQueueEntered(productId, cashierId);
        }
    }

    private void notifyReleased(String productId, String cashierId) {
        for (LockEventListener l : listeners) {
            l.onLockReleased(productId, cashierId);
        }
    }
}
