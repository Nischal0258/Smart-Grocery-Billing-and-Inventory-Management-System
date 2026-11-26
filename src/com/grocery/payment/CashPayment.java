package com.grocery.payment;

/**
 * Concrete Cash payment implementation. Handles cash tendered and change return.
 */
public class CashPayment implements Payable {
    private final double amountTendered;
    private double changeDue;
    private String transactionId;
    private boolean processed = false;

    public CashPayment(double amountTendered) {
        this.amountTendered = amountTendered;
    }

    @Override
    public boolean processPayment(double amount) {
        if (amountTendered < amount) {
            this.changeDue = 0.0;
            this.processed = false;
            return false;
        }
        this.changeDue = amountTendered - amount;
        this.transactionId = "CSH-" + System.currentTimeMillis();
        this.processed = true;
        return true;
    }

    @Override
    public String getPaymentMode() {
        return "CASH";
    }

    @Override
    public String getTransactionId() {
        return transactionId;
    }

    @Override
    public String getConfirmationMessage() {
        if (!processed) {
            return "Cash tender insufficient.";
        }
        return String.format("Paid Cash: ₹%.2f | Change Returned: ₹%.2f", amountTendered, changeDue);
    }

    public double getAmountTendered() {
        return amountTendered;
    }

    public double getChangeDue() {
        return changeDue;
    }
}
