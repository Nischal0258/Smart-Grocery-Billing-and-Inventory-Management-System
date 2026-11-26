package com.grocery.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Concrete subclass representing perishable items (milk, yogurt, fruits, bakery).
 * Demonstrates Inheritance and Polymorphic tax rate override (5% GST).
 */
public class PerishableProduct extends Product {
    private LocalDate expiryDate;

    public PerishableProduct(String id, String name, double basePrice, int stockQuantity,
                            int lowStockThreshold, LocalDate expiryDate) {
        super(id, name, basePrice, stockQuantity, lowStockThreshold);
        this.expiryDate = expiryDate != null ? expiryDate : LocalDate.now().plusDays(7);
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate != null ? expiryDate : LocalDate.now().plusDays(7);
    }

    /**
     * Checks if this product is past its shelf life.
     */
    public boolean isExpired() {
        return LocalDate.now().isAfter(expiryDate);
    }

    /**
     * Returns days remaining until expiration (negative if already expired).
     */
    public long daysUntilExpiry() {
        return ChronoUnit.DAYS.between(LocalDate.now(), expiryDate);
    }

    @Override
    public double getTaxRate() {
        return 0.05; // 5% GST for essential perishables
    }

    @Override
    public String getCategoryName() {
        return "Perishable Goods";
    }

    @Override
    public String getCategoryCode() {
        return "PERISHABLE";
    }

    @Override
    public String getSpecificAttributes() {
        return "Expiry: " + expiryDate + (isExpired() ? " [EXPIRED!]" : " (" + daysUntilExpiry() + "d left)");
    }
}
