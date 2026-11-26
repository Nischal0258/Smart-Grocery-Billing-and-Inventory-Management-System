package com.grocery.model;

import java.time.LocalDateTime;

/**
 * Immutable historical sales log record used for financial and trend reporting.
 */
public class SalesRecord {
    private final String billId;
    private final LocalDateTime timestamp;
    private final String cashierUsername;
    private final String customerIdentifier;
    private final String itemSummary;
    private final double subtotal;
    private final double tax;
    private final double discount;
    private final double grandTotal;
    private final String paymentMode;
    private final String transactionId;

    public SalesRecord(String billId, LocalDateTime timestamp, String cashierUsername,
                       String customerIdentifier, String itemSummary, double subtotal,
                       double tax, double discount, double grandTotal,
                       String paymentMode, String transactionId) {
        this.billId = billId;
        this.timestamp = timestamp;
        this.cashierUsername = cashierUsername;
        this.customerIdentifier = customerIdentifier;
        this.itemSummary = itemSummary;
        this.subtotal = subtotal;
        this.tax = tax;
        this.discount = discount;
        this.grandTotal = grandTotal;
        this.paymentMode = paymentMode;
        this.transactionId = transactionId;
    }

    public String getBillId() { return billId; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getCashierUsername() { return cashierUsername; }
    public String getCustomerIdentifier() { return customerIdentifier; }
    public String getItemSummary() { return itemSummary; }
    public double getSubtotal() { return subtotal; }
    public double getTax() { return tax; }
    public double getDiscount() { return discount; }
    public double getGrandTotal() { return grandTotal; }
    public String getPaymentMode() { return paymentMode; }
    public String getTransactionId() { return transactionId; }
}
