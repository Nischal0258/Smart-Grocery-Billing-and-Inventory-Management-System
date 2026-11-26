package com.grocery.discount;

import com.grocery.model.Product;

/**
 * Null Object implementation — applies zero discount.
 */
public class NoDiscount extends DiscountPolicy {
    @Override
    public double calculateDiscount(Product product, int quantity) {
        return 0.0;
    }

    @Override
    public String getPolicyName() {
        return "Standard (No Discount)";
    }

    @Override
    public String getDescription() {
        return "Regular pricing with no discount applied.";
    }
}
