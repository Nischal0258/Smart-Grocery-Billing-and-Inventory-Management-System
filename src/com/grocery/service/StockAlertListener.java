package com.grocery.service;

/**
 * Listener interface for stock alert notifications.
 * Implementers receive non-blocking notifications on the EDT.
 */
public interface StockAlertListener {
    /**
     * Called when a product's stock is depleted (reaches 0).
     * @param event the stock alert event
     */
    void onStockDepleted(StockAlertEvent event);

    /**
     * Called when a product's stock reaches its low threshold.
     * @param event the stock alert event
     */
    void onStockLow(StockAlertEvent event);

    /**
     * Called when a previously out-of-stock product is restocked.
     * @param event the stock alert event
     */
    void onRestocked(StockAlertEvent event);
}