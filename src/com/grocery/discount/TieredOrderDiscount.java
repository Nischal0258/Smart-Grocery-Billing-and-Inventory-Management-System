package com.grocery.discount;

import com.grocery.model.Product;

/**
 * Order-level tiered discount: Provides a flat or percentage discount when the
 * overall shopping cart total crosses a spend threshold (e.g. Spend ₹1000, get ₹100 off).
 */
public class TieredOrderDiscount extends DiscountPolicy {
    private final double spendThreshold;
    private final double flatSavings;

    public TieredOrderDiscount(double spendThreshold, double flatSavings) {
        this.spendThreshold = Math.max(100.0, spendThreshold);
        this.flatSavings = Math.max(10.0, flatSavings);
    }

    public TieredOrderDiscount() {
        this(1000.0, 100.0); // Default: Spend ₹1000, get ₹100 off
    }

    public double getSpendThreshold() {
        return spendThreshold;
    }

    public double getFlatSavings() {
        return flatSavings;
    }

    @Override
    public double calculateDiscount(Product product, int quantity) {
        // Line-level: zero, evaluated at order total level
        return 0.0;
    }

    public double calculateOrderDiscount(double cartSubtotal) {
        if (cartSubtotal >= spendThreshold) {
            return flatSavings;
        }
        return 0.0;
    }

    @Override
    public String getPolicyName() {
        return String.format("Big Basket Bonanza (₹%.0f off on ₹%.0f+)", flatSavings, spendThreshold);
    }

    @Override
    public String getDescription() {
        return String.format("Instant flat ₹%.0f off when total bill exceeds ₹%.0f.", flatSavings, spendThreshold);
    }
}
