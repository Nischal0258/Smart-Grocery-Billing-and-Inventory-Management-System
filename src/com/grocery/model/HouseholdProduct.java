package com.grocery.model;

/**
 * Concrete subclass representing household cleaning, laundry, and disinfectant items.
 * Attracts 18% GST.
 */
public class HouseholdProduct extends Product {
    private boolean hazardousWarning;

    public HouseholdProduct(String id, String name, double basePrice, int stockQuantity,
                            int lowStockThreshold, boolean hazardousWarning) {
        super(id, name, basePrice, stockQuantity, lowStockThreshold);
        this.hazardousWarning = hazardousWarning;
    }

    public boolean isHazardousWarning() {
        return hazardousWarning;
    }

    public void setHazardousWarning(boolean hazardousWarning) {
        this.hazardousWarning = hazardousWarning;
    }

    @Override
    public double getTaxRate() {
        return 0.18; // 18% standard GST for chemical/cleaning items
    }

    @Override
    public String getCategoryName() {
        return "Household Supplies";
    }

    @Override
    public String getCategoryCode() {
        return "HOUSEHOLD";
    }

    @Override
    public String getSpecificAttributes() {
        return hazardousWarning ? "Caution: Keep out of reach of children" : "Standard Household";
    }
}
