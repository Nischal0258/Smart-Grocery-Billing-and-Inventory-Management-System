package com.grocery.discount;

import com.grocery.model.Product;

/**
 * Membership loyalty discount: Rewards enrolled store club members with flat 5% or 8% off.
 */
public class MemberLoyaltyDiscount extends DiscountPolicy {
    private final double loyaltyRate;

    public MemberLoyaltyDiscount(double loyaltyRate) {
        this.loyaltyRate = loyaltyRate;
    }

    public MemberLoyaltyDiscount() {
        this(0.05); // Default 5% club member privilege
    }

    @Override
    public double calculateDiscount(Product product, int quantity) {
        if (product == null || quantity <= 0) return 0.0;
        return (product.getBasePrice() * quantity) * loyaltyRate;
    }

    @Override
    public String getPolicyName() {
        return String.format("Club Member Privileges (%.0f%% Off)", loyaltyRate * 100);
    }

    @Override
    public String getDescription() {
        return String.format("Exclusive discount of %.0f%% for registered store loyalty members.", loyaltyRate * 100);
    }
}
