package com.grocery.discount;

import com.grocery.model.Product;

/**
 * Seasonal promotional discount: Flat percentage deduction across all eligible items.
 */
public class SeasonalDiscount extends DiscountPolicy {
    private final String festivalName;
    private final double discountRate; // e.g. 0.15 for 15%

    public SeasonalDiscount(String festivalName, double discountRate) {
        this.festivalName = festivalName != null ? festivalName : "Festive Promo";
        this.discountRate = Math.min(0.50, Math.max(0.01, discountRate));
    }

    public SeasonalDiscount() {
        this("Festival Festive Sale", 0.15); // Default 15% promo
    }

    @Override
    public double calculateDiscount(Product product, int quantity) {
        if (product == null || quantity <= 0) {
            return 0.0;
        }
        return (product.getBasePrice() * quantity) * discountRate;
    }

    @Override
    public String getPolicyName() {
        return String.format("%s (%.0f%% Off)", festivalName, discountRate * 100);
    }

    @Override
    public String getDescription() {
        return String.format("Storewide seasonal promotional offer: %.0f%% off.", discountRate * 100);
    }
}
