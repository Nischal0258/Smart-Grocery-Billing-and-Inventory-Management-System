package com.grocery.service;

import com.grocery.dao.ProductDAO;
import com.grocery.model.InsufficientStockException;
import com.grocery.model.PerishableProduct;
import com.grocery.model.Product;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service managing inventory operations, stock mutations, and safety limits.
 */
public class InventoryService {
    private final ProductDAO productDAO;
    private final AlertService alertService;
    private final List<StockAlertListener> alertListeners = new ArrayList<>();
    private final java.util.Map<String, Long> lastAlertTime = new java.util.concurrent.ConcurrentHashMap<>();
    private static final long ALERT_DEDUPE_WINDOW_MS = 5000; // 5 seconds per product ID

    public InventoryService(ProductDAO productDAO, AlertService alertService) {
        this.productDAO = productDAO;
        this.alertService = alertService;
    }

    /**
     * Register a listener for stock alert events.
     * Notifications are delivered on the Event Dispatch Thread.
     */
    public synchronized void addStockAlertListener(StockAlertListener listener) {
        if (listener != null && !alertListeners.contains(listener)) {
            alertListeners.add(listener);
        }
    }

    /**
     * Unregister a stock alert listener.
     */
    public synchronized void removeStockAlertListener(StockAlertListener listener) {
        alertListeners.remove(listener);
    }

    private void fireStockAlert(StockAlertEvent event) {
        String key = event.getProduct().getId() + ":" + event.getType().name();
        long now = System.currentTimeMillis();
        Long lastTime = lastAlertTime.get(key);
        if (lastTime != null && (now - lastTime) < ALERT_DEDUPE_WINDOW_MS) {
            return; // Suppress duplicate alert within window
        }
        lastAlertTime.put(key, now);

        // Deliver on EDT for Swing safety
        for (StockAlertListener listener : new ArrayList<>(alertListeners)) {
            final StockAlertListener l = listener;
            final StockAlertEvent e = event;
            javax.swing.SwingUtilities.invokeLater(() -> {
                switch (e.getType()) {
                    case OUT_OF_STOCK:
                        l.onStockDepleted(e);
                        break;
                    case LOW_STOCK:
                        l.onStockLow(e);
                        break;
                    case RESTOCKED:
                        l.onRestocked(e);
                        break;
                }
            });
        }
    }

    public synchronized List<Product> getAllProducts() {
        return productDAO.getAllProducts();
    }

    public synchronized Optional<Product> getProductById(String id) {
        return productDAO.findById(id);
    }

    public synchronized List<Product> searchProducts(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllProducts();
        }
        String clean = keyword.trim().toLowerCase();
        return getAllProducts().stream()
                .filter(p -> p.getId().toLowerCase().contains(clean) ||
                             p.getName().toLowerCase().contains(clean) ||
                             p.getCategoryName().toLowerCase().contains(clean))
                .collect(Collectors.toList());
    }

    public synchronized boolean addProduct(Product p) {
        return productDAO.addProduct(p);
    }

    public synchronized boolean updateProduct(Product p) {
        return productDAO.updateProduct(p);
    }

    public synchronized boolean deleteProduct(String id) {
        return productDAO.deleteProduct(id);
    }

    public synchronized void deductStock(String productId, int qty) throws InsufficientStockException {
        Product p = productDAO.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
        
        int previousStock = p.getStockQuantity();
        p.deductStock(qty);
        productDAO.updateProduct(p);

        // Fire alerts based on new stock level
        int currentStock = p.getStockQuantity();
        if (currentStock == 0) {
            fireStockAlert(new StockAlertEvent(p, previousStock, currentStock, StockAlertEvent.AlertType.OUT_OF_STOCK));
        } else if (currentStock <= p.getLowStockThreshold() && previousStock > p.getLowStockThreshold()) {
            fireStockAlert(new StockAlertEvent(p, previousStock, currentStock, StockAlertEvent.AlertType.LOW_STOCK));
        }
    }

    public synchronized void restock(String productId, int qty) {
        Product p = productDAO.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
        
        int previousStock = p.getStockQuantity();
        p.addStock(qty);
        productDAO.updateProduct(p);

        int currentStock = p.getStockQuantity();
        if (previousStock == 0 && currentStock > 0) {
            fireStockAlert(new StockAlertEvent(p, previousStock, currentStock, StockAlertEvent.AlertType.RESTOCKED));
        } else if (previousStock <= p.getLowStockThreshold() && currentStock > p.getLowStockThreshold()) {
            // Optional: notify that low stock condition cleared
        }
    }

    public synchronized List<Product> getLowStockProducts() {
        return alertService.filterLowStock(getAllProducts());
    }

    public synchronized List<PerishableProduct> getExpiredProducts() {
        return alertService.filterExpired(getAllProducts());
    }

    public synchronized List<PerishableProduct> getNearExpiryProducts(int daysThreshold) {
        return alertService.filterNearExpiry(getAllProducts(), daysThreshold);
    }

    public synchronized List<Product> getOutOfStockProducts() {
        return alertService.filterOutOfStock(getAllProducts());
    }
}
