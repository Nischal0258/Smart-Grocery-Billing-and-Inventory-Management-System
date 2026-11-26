package com.grocery.discount;

import com.grocery.model.Product;

/**
 * Abstract strategy demonstrating Polymorphism for discount calculation.
 */
public abstract class DiscountPolicy {
    /**
     * Calculates discount amount for a given line item.
     * @param product The product being purchased
     * @param quantity The quantity being purchased
     * @return Absolute discount amount in currency
     */
    public abstract double calculateDiscount(Product product, int quantity);

    /**
     * Display name for UI / receipts.
     */
    public abstract String getPolicyName();

    /**
     * Human-readable description of criteria.
     */
    public abstract String getDescription();

    @Override
    public String toString() {
        return getPolicyName();
    }
}
