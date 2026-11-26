package com.grocery.payment;

/**
 * Interface defining the contract for all tender and payment settlement modes.
 * Demonstrates the Interface OOP principle and Dependency Inversion.
 */
public interface Payable {
    /**
     * Executes the payment authorization and settlement.
     * @param amount The total bill amount to be charged
     * @return true if payment successfully collected, false otherwise
     */
    boolean processPayment(double amount);

    /**
     * Returns the tender identifier (CASH, UPI, CARD).
     */
    String getPaymentMode();

    /**
     * Returns an auditable reference or transaction ID.
     */
    String getTransactionId();

    /**
     * Informative message describing the outcome for receipts and UI.
     */
    String getConfirmationMessage();
}
