package com.grocery.service;

import com.grocery.model.Product;
import java.time.LocalDateTime;

/**
 * Event fired when a product's stock level crosses a critical threshold.
 */
public class StockAlertEvent {
    public enum AlertType {
        OUT_OF_STOCK,   // Stock reached 0
        LOW_STOCK,      // Stock reached low threshold
        RESTOCKED       // Stock was 0, now > 0
    }

    private final Product product;
    private final int previousStock;
    private final int currentStock;
    private final AlertType type;
    private final LocalDateTime timestamp;

    public StockAlertEvent(Product product, int previousStock, int currentStock, AlertType type) {
        this.product = product;
        this.previousStock = previousStock;
        this.currentStock = currentStock;
        this.type = type;
        this.timestamp = LocalDateTime.now();
    }

    public Product getProduct() { return product; }
    public int getPreviousStock() { return previousStock; }
    public int getCurrentStock() { return currentStock; }
    public AlertType getType() { return type; }
    public LocalDateTime getTimestamp() { return timestamp; }

    public String getMessage() {
        switch (type) {
            case OUT_OF_STOCK:
                return String.format("OUT OF STOCK: %s (%s) — was %d, now 0", product.getName(), product.getId(), previousStock);
            case LOW_STOCK:
                return String.format("LOW STOCK: %s (%s) — only %d left (threshold: %d)", product.getName(), product.getId(), currentStock, product.getLowStockThreshold());
            case RESTOCKED:
                return String.format("RESTOCKED: %s (%s) — was 0, now %d", product.getName(), product.getId(), currentStock);
            default:
                return "Stock alert: " + product.getName();
        }
    }
}