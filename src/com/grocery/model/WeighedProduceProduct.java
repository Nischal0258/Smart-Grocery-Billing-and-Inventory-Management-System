package com.grocery.model;

/**
 * Concrete subclass representing bulk loose produce sold by weight
 * (fresh fruits, vegetables, grains).
 * Demonstrates Class Inheritance (extending Product) and Polymorphism
 * as specified in PPT Slide 4 ("packaged goods vs. weighed produce").
 */
public class WeighedProduceProduct extends Product {
    private double tareWeightKg;
    private boolean organic;
    private String originRegion;

    public WeighedProduceProduct(String id, String name, double pricePerKg, int stockQuantityKg,
                                 int lowStockThresholdKg, double tareWeightKg, boolean organic, String originRegion) {
        super(id, name, pricePerKg, stockQuantityKg, lowStockThresholdKg);
        this.tareWeightKg = Math.max(0.0, tareWeightKg);
        this.organic = organic;
        this.originRegion = (originRegion != null && !originRegion.trim().isEmpty()) ? originRegion.trim() : "Local Farm";
    }

    public double getPricePerKg() {
        return getBasePrice();
    }

    public void setPricePerKg(double pricePerKg) {
        setBasePrice(pricePerKg);
    }

    public double getTareWeightKg() {
        return tareWeightKg;
    }

    public void setTareWeightKg(double tareWeightKg) {
        this.tareWeightKg = Math.max(0.0, tareWeightKg);
    }

    public boolean isOrganic() {
        return organic;
    }

    public void setOrganic(boolean organic) {
        this.organic = organic;
    }

    public String getOriginRegion() {
        return originRegion;
    }

    public void setOriginRegion(String originRegion) {
        this.originRegion = originRegion;
    }

    /**
     * Calculates the net cost given the gross scale measurement in kilograms.
     */
    public double calculateNetPrice(double grossWeightKg) {
        double netWeight = Math.max(0.0, grossWeightKg - tareWeightKg);
        return netWeight * getBasePrice();
    }

    @Override
    public double getTaxRate() {
        // Fresh farm produce attracts 0% (exempt) or 5% for branded/graded organic produce
        return organic ? 0.05 : 0.00;
    }

    @Override
    public String getCategoryName() {
        return "Weighed Produce";
    }

    @Override
    public String getCategoryCode() {
        return "WEIGHED_PRODUCE";
    }

    @Override
    public String getSpecificAttributes() {
        return String.format("Price/Kg: ₹%.2f | Tare: %.2fkg | Origin: %s%s",
                getBasePrice(), tareWeightKg, originRegion, organic ? " (Organic 5% GST)" : " (0% GST)");
    }
}
