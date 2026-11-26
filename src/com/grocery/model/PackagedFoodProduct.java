package com.grocery.model;

/**
 * Concrete subclass representing packaged foods, staples, and dry snacks.
 * Demonstrates Inheritance and Polymorphic tax rate override (12% GST).
 */
public class PackagedFoodProduct extends Product {
    private double netWeightGrams;

    public PackagedFoodProduct(String id, String name, double basePrice, int stockQuantity,
                               int lowStockThreshold, double netWeightGrams) {
        super(id, name, basePrice, stockQuantity, lowStockThreshold);
        this.netWeightGrams = Math.max(0.0, netWeightGrams);
    }

    public double getNetWeightGrams() {
        return netWeightGrams;
    }

    public void setNetWeightGrams(double netWeightGrams) {
        this.netWeightGrams = Math.max(0.0, netWeightGrams);
    }

    @Override
    public double getTaxRate() {
        return 0.12; // 12% GST for processed packaged foods
    }

    @Override
    public String getCategoryName() {
        return "Packaged Food";
    }

    @Override
    public String getCategoryCode() {
        return "PACKAGED";
    }

    @Override
    public String getSpecificAttributes() {
        return String.format("Net Weight: %.0fg", netWeightGrams);
    }
}
