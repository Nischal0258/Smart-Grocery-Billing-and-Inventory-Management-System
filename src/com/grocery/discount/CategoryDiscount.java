package com.grocery.discount;

import com.grocery.model.Product;

/**
 * Category-specific discount: Applies discount only to matching product category (e.g. Household or Perishables).
 */
public class CategoryDiscount extends DiscountPolicy {
    private final String targetCategoryCode;
    private final String displayCategoryName;
    private final double discountRate;

    public CategoryDiscount(String targetCategoryCode, String displayCategoryName, double discountRate) {
        this.targetCategoryCode = targetCategoryCode != null ? targetCategoryCode.toUpperCase() : "HOUSEHOLD";
        this.displayCategoryName = displayCategoryName != null ? displayCategoryName : "Category";
        this.discountRate = Math.min(0.50, Math.max(0.01, discountRate));
    }

    public CategoryDiscount() {
        this("HOUSEHOLD", "Household Supplies", 0.15); // Default 15% off Household
    }

    @Override
    public double calculateDiscount(Product product, int quantity) {
        if (product == null || quantity <= 0) return 0.0;
        if (targetCategoryCode.equalsIgnoreCase(product.getCategoryCode())) {
            return (product.getBasePrice() * quantity) * discountRate;
        }
        return 0.0;
    }

    @Override
    public String getPolicyName() {
        return String.format("%s Promo (%.0f%% Off)", displayCategoryName, discountRate * 100);
    }

    @Override
    public String getDescription() {
        return String.format("Save %.0f%% on all items under '%s' category.", discountRate * 100, displayCategoryName);
    }
}
