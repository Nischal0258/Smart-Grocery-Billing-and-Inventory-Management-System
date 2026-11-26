package com.grocery.model;

/**
 * Concrete subclass representing personal hygiene, cosmetics, and oral care products.
 * Attracts 18% GST.
 */
public class PersonalCareProduct extends Product {
    private String brand;

    public PersonalCareProduct(String id, String name, double basePrice, int stockQuantity,
                               int lowStockThreshold, String brand) {
        super(id, name, basePrice, stockQuantity, lowStockThreshold);
        this.brand = brand != null ? brand.trim() : "Generic";
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand != null ? brand.trim() : "Generic";
    }

    @Override
    public double getTaxRate() {
        return 0.18; // 18% GST for personal care & beauty
    }

    @Override
    public String getCategoryName() {
        return "Personal Care";
    }

    @Override
    public String getCategoryCode() {
        return "PERSONAL_CARE";
    }

    @Override
    public String getSpecificAttributes() {
        return "Brand: " + brand;
    }
}
