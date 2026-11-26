package com.grocery.model;

/**
 * Concrete subclass representing cold drinks, bottled juices, and water.
 * Demonstrates Inheritance and Polymorphism.
 */
public class BeverageProduct extends Product {
    private double volumeMl;
    private boolean carbonated;

    public BeverageProduct(String id, String name, double basePrice, int stockQuantity,
                           int lowStockThreshold, double volumeMl, boolean carbonated) {
        super(id, name, basePrice, stockQuantity, lowStockThreshold);
        this.volumeMl = Math.max(0.0, volumeMl);
        this.carbonated = carbonated;
    }

    public double getVolumeMl() {
        return volumeMl;
    }

    public void setVolumeMl(double volumeMl) {
        this.volumeMl = Math.max(0.0, volumeMl);
    }

    public boolean isCarbonated() {
        return carbonated;
    }

    public void setCarbonated(boolean carbonated) {
        this.carbonated = carbonated;
    }

    @Override
    public double getTaxRate() {
        // Carbonated beverages attract higher tax (18%), non-carbonated 12%
        return carbonated ? 0.18 : 0.12;
    }

    @Override
    public String getCategoryName() {
        return "Beverages";
    }

    @Override
    public String getCategoryCode() {
        return "BEVERAGE";
    }

    @Override
    public String getSpecificAttributes() {
        return String.format("Volume: %.0fml%s", volumeMl, carbonated ? " (Carbonated)" : "");
    }
}
