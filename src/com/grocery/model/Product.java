package com.grocery.model;

import java.util.Objects;

/**
 * Abstract base class demonstrating OOP Abstraction, Encapsulation,
 * and providing common properties for all grocery inventory items.
 */
public abstract class Product {
    private String id;
    private String name;
    private double basePrice;
    private int stockQuantity;
    private int lowStockThreshold;

    public Product(String id, String name, double basePrice, int stockQuantity, int lowStockThreshold) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Product ID cannot be null or empty.");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Product name cannot be null or empty.");
        }
        if (basePrice < 0.0) {
            throw new IllegalArgumentException("Base price cannot be negative.");
        }
        if (stockQuantity < 0) {
            throw new IllegalArgumentException("Stock quantity cannot be negative.");
        }
        if (lowStockThreshold < 0) {
            throw new IllegalArgumentException("Low stock threshold cannot be negative.");
        }

        this.id = id.trim().toUpperCase();
        this.name = name.trim();
        this.basePrice = basePrice;
        this.stockQuantity = stockQuantity;
        this.lowStockThreshold = lowStockThreshold;
    }

    // Encapsulated Getters
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public int getLowStockThreshold() {
        return lowStockThreshold;
    }

    // Encapsulated Setters with validation
    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Product name cannot be empty.");
        }
        this.name = name.trim();
    }

    public void setBasePrice(double basePrice) {
        if (basePrice < 0.0) {
            throw new IllegalArgumentException("Base price cannot be negative.");
        }
        this.basePrice = basePrice;
    }

    public void setStockQuantity(int stockQuantity) {
        if (stockQuantity < 0) {
            throw new IllegalArgumentException("Stock quantity cannot be negative.");
        }
        this.stockQuantity = stockQuantity;
    }

    public void setLowStockThreshold(int lowStockThreshold) {
        if (lowStockThreshold < 0) {
            throw new IllegalArgumentException("Threshold cannot be negative.");
        }
        this.lowStockThreshold = lowStockThreshold;
    }

    /**
     * Atomically adds stock.
     */
    public void addStock(int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Added stock quantity must be positive.");
        }
        this.stockQuantity += qty;
    }

    /**
     * Atomically deducts stock with validation against current level.
     */
    public void deductStock(int qty) throws InsufficientStockException {
        if (qty <= 0) {
            throw new IllegalArgumentException("Deduction quantity must be positive.");
        }
        if (qty > this.stockQuantity) {
            throw new InsufficientStockException(this.id, qty, this.stockQuantity);
        }
        this.stockQuantity -= qty;
    }

    /**
     * Checks if stock level is currently at or below the safety threshold.
     */
    public boolean isLowStock() {
        return this.stockQuantity <= this.lowStockThreshold;
    }

    // --- Polymorphic Abstract Methods ---
    /**
     * Returns statutory tax rate (e.g. 0.05 for 5%, 0.12 for 12%, 0.18 for 18%).
     */
    public abstract double getTaxRate();

    /**
     * Human-readable category label.
     */
    public abstract String getCategoryName();

    /**
     * Returns a string describing subclass-specific attributes.
     */
    public abstract String getSpecificAttributes();

    /**
     * Category code for serialization / identification.
     */
    public abstract String getCategoryCode();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Product product = (Product) o;
        return Objects.equals(id, product.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (₹%.2f) - Stock: %d", id, name, basePrice, stockQuantity);
    }
}
