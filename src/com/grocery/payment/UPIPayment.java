package com.grocery.payment;

/**
 * Concrete Unified Payments Interface (UPI) settlement implementation.
 */
public class UPIPayment implements Payable {
    private final String upiId;
    private String transactionId;
    private boolean processed = false;

    public UPIPayment(String upiId) {
        this.upiId = (upiId != null && !upiId.trim().isEmpty()) ? upiId.trim() : "customer@upi";
    }

    @Override
    public boolean processPayment(double amount) {
        if (amount <= 0.0) return false;
        // Simulates instant UPI handshake verification
        long randomSeed = (long) (Math.random() * 900000L) + 100000L;
        this.transactionId = "UPI-" + randomSeed + "-" + System.currentTimeMillis() % 10000;
        this.processed = true;
        return true;
    }

    @Override
    public String getPaymentMode() {
        return "UPI";
    }

    @Override
    public String getTransactionId() {
        return transactionId;
    }

    @Override
    public String getConfirmationMessage() {
        if (!processed) return "UPI transaction failed.";
        return String.format("UPI Settlement Approved (VPA: %s) [Ref: %s]", upiId, transactionId);
    }

    public String getUpiId() {
        return upiId;
    }
}
