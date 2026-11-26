package com.grocery.discount;

import com.grocery.model.Product;

/**
 * Bulk buying discount: Gives a percentage off when quantity reaches a minimum threshold.
 */
public class BulkDiscount extends DiscountPolicy {
    private final int minimumQuantity;
    private final double discountRate; // e.g. 0.10 for 10%

    public BulkDiscount(int minimumQuantity, double discountRate) {
        this.minimumQuantity = Math.max(2, minimumQuantity);
        this.discountRate = Math.min(0.50, Math.max(0.01, discountRate));
    }

    public BulkDiscount() {
        this(5, 0.10); // Default: 10% off on 5 or more units
    }

    @Override
    public double calculateDiscount(Product product, int quantity) {
        if (product == null || quantity < minimumQuantity) {
            return 0.0;
        }
        double baseTotal = product.getBasePrice() * quantity;
        return baseTotal * discountRate;
    }

    @Override
    public String getPolicyName() {
        return String.format("Bulk Saver (%.0f%% off for %d+ units)", discountRate * 100, minimumQuantity);
    }

    @Override
    public String getDescription() {
        return String.format("Save %.0f%% automatically when purchasing %d or more of the same item.",
                discountRate * 100, minimumQuantity);
    }
}
