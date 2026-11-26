package com.grocery.model;

/**
 * Custom checked exception thrown when an operation requests more stock
 * than is currently available in inventory.
 */
public class InsufficientStockException extends Exception {
    private final String productId;
    private final int requested;
    private final int available;

    public InsufficientStockException(String productId, int requested, int available) {
        super(String.format("Insufficient stock for product [%s]. Requested: %d, Available: %d",
                productId, requested, available));
        this.productId = productId;
        this.requested = requested;
        this.available = available;
    }

    public String getProductId() {
        return productId;
    }

    public int getRequested() {
        return requested;
    }

    public int getAvailable() {
        return available;
    }
}
