package com.grocery.payment;

/**
 * Concrete Credit/Debit Card settlement implementation.
 */
public class CardPayment implements Payable {
    private final String cardLastFour;
    private final String cardType; // VISA, MASTERCARD, RUPAY
    private String transactionId;
    private boolean processed = false;

    public CardPayment(String cardNumber, String cardType) {
        String cleanNumber = (cardNumber != null) ? cardNumber.replaceAll("\\s+", "") : "0000";
        if (cleanNumber.length() >= 4) {
            this.cardLastFour = cleanNumber.substring(cleanNumber.length() - 4);
        } else {
            this.cardLastFour = "9999";
        }
        this.cardType = (cardType != null && !cardType.trim().isEmpty()) ? cardType.trim().toUpperCase() : "CARD";
    }

    @Override
    public boolean processPayment(double amount) {
        if (amount <= 0.0) return false;
        long authCode = (long) (Math.random() * 900000L) + 100000L;
        this.transactionId = "CRD-" + cardType + "-" + authCode;
        this.processed = true;
        return true;
    }

    @Override
    public String getPaymentMode() {
        return "CARD";
    }

    @Override
    public String getTransactionId() {
        return transactionId;
    }

    @Override
    public String getConfirmationMessage() {
        if (!processed) return "Card authorization declined.";
        return String.format("%s ending in **%s** charged successfully [Auth: %s]",
                cardType, cardLastFour, transactionId);
    }

    public String getCardLastFour() {
        return cardLastFour;
    }
}
