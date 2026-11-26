package com.grocery.model;

/**
 * Represents a single line item in a customer's shopping cart or bill.
 * Encapsulates the product, quantity, calculated tax, applied discount, and net total.
 */
public class BillItem {
    private final Product product;
    private int quantity;
    private double unitPrice;
    private double taxRate;
    private double taxAmount;
    private double discountAmount;
    private double lineTotal;

    public BillItem(Product product, int quantity, double discountAmount) {
        if (product == null) {
            throw new IllegalArgumentException("Product cannot be null");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        this.product = product;
        this.quantity = quantity;
        this.unitPrice = product.getBasePrice();
        this.taxRate = product.getTaxRate();
        this.discountAmount = Math.max(0.0, discountAmount);
        recalculate();
    }

    public void setQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        this.quantity = quantity;
        recalculate();
    }

    public void setDiscountAmount(double discountAmount) {
        this.discountAmount = Math.max(0.0, discountAmount);
        recalculate();
    }

    private void recalculate() {
        double sub = (unitPrice * quantity) - discountAmount;
        if (sub < 0.0) sub = 0.0;
        this.taxAmount = sub * taxRate;
        this.lineTotal = sub + this.taxAmount;
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public double getTaxRate() {
        return taxRate;
    }

    public double getTaxAmount() {
        return taxAmount;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    public double getLineTotal() {
        return lineTotal;
    }

    public double getBaseSubtotal() {
        return unitPrice * quantity;
    }
}
