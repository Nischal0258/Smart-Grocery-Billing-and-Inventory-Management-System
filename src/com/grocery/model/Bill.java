package com.grocery.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Encapsulates an entire grocery sales transaction (bill).
 */
public class Bill {
    private final String billId;
    private final LocalDateTime timestamp;
    private final String cashierUsername;
    private String customerIdentifier;
    private final List<BillItem> items = new ArrayList<>();

    private double subtotal;
    private double totalTax;
    private double totalDiscount;
    private double grandTotal;

    private String paymentMode;
    private String transactionId;
    private boolean finalized = false;

    public Bill(String billId, String cashierUsername, String customerIdentifier) {
        this.billId = billId;
        this.timestamp = LocalDateTime.now();
        this.cashierUsername = cashierUsername != null ? cashierUsername : "cashier";
        this.customerIdentifier = customerIdentifier != null ? customerIdentifier : "Walk-in";
    }

    public void addItem(BillItem item) {
        if (finalized) {
            throw new IllegalStateException("Cannot modify a finalized bill.");
        }
        items.add(item);
        recalculateTotals();
    }

    public void removeItem(int index) {
        if (finalized) {
            throw new IllegalStateException("Cannot modify a finalized bill.");
        }
        if (index >= 0 && index < items.size()) {
            items.remove(index);
            recalculateTotals();
        }
    }

    public void clear() {
        if (finalized) {
            throw new IllegalStateException("Cannot modify a finalized bill.");
        }
        items.clear();
        recalculateTotals();
    }

    public void recalculateTotals() {
        double sub = 0.0;
        double tax = 0.0;
        double disc = 0.0;

        for (BillItem item : items) {
            sub += item.getBaseSubtotal();
            tax += item.getTaxAmount();
            disc += item.getDiscountAmount();
        }

        this.subtotal = sub;
        this.totalTax = tax;
        this.totalDiscount = disc;
        this.grandTotal = Math.max(0.0, (sub - disc) + tax);
    }

    /**
     * Applies an order-level discount (e.g. tier/coupon) after line discounts.
     */
    public void applyAdditionalOrderDiscount(double additionalDiscount) {
        if (additionalDiscount > 0.0) {
            this.totalDiscount += additionalDiscount;
            this.grandTotal = Math.max(0.0, (this.subtotal - this.totalDiscount) + this.totalTax);
        }
    }

    public void finalizeBill(String paymentMode, String transactionId) {
        this.paymentMode = paymentMode;
        this.transactionId = transactionId;
        this.finalized = true;
    }

    public String getBillId() { return billId; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getCashierUsername() { return cashierUsername; }
    public String getCustomerIdentifier() { return customerIdentifier; }
    public void setCustomerIdentifier(String customerIdentifier) { this.customerIdentifier = customerIdentifier; }
    public List<BillItem> getItems() { return Collections.unmodifiableList(items); }
    public double getSubtotal() { return subtotal; }
    public double getTotalTax() { return totalTax; }
    public double getTotalDiscount() { return totalDiscount; }
    public double getGrandTotal() { return grandTotal; }
    public String getPaymentMode() { return paymentMode; }
    public String getTransactionId() { return transactionId; }
    public boolean isFinalized() { return finalized; }
}
