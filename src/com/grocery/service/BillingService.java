package com.grocery.service;

import com.grocery.dao.SalesDAO;
import com.grocery.discount.DiscountPolicy;
import com.grocery.discount.TieredOrderDiscount;
import com.grocery.model.*;
import com.grocery.payment.Payable;
import com.grocery.util.ReceiptFormatter;

import java.io.File;
import java.io.IOException;

/**
 * Core Point of Sale (POS) transaction engine.
 * Coordinates between Cart, Inventory mutations, Discount strategies, and Payment interfaces.
 */
public class BillingService {
    private final InventoryService inventoryService;
    private final SalesDAO salesDAO;
    private Bill currentBill;
    private long billCounter = 1000;

    public BillingService(InventoryService inventoryService, SalesDAO salesDAO) {
        this.inventoryService = inventoryService;
        this.salesDAO = salesDAO;
        initNewBill("cashier", "Walk-in Customer");
    }

    public synchronized void initNewBill(String cashier, String customer) {
        billCounter = System.currentTimeMillis() % 100000;
        String billId = "INV-" + billCounter;
        this.currentBill = new Bill(billId, cashier, customer);
    }

    public synchronized Bill getCurrentBill() {
        return currentBill;
    }

    /**
     * Adds an item to the current bill with real-time stock validation and dynamic discount.
     */
    public synchronized void addItem(String productId, int quantity, DiscountPolicy discountPolicy)
            throws InsufficientStockException {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }

        Product product = inventoryService.getProductById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product ID not found: " + productId));

        // Check stock availability
        int alreadyInCart = currentBill.getItems().stream()
                .filter(i -> i.getProduct().getId().equalsIgnoreCase(productId))
                .mapToInt(BillItem::getQuantity)
                .sum();

        if (alreadyInCart + quantity > product.getStockQuantity()) {
            throw new InsufficientStockException(productId, alreadyInCart + quantity, product.getStockQuantity());
        }

        // Calculate polymorphic discount
        double discount = 0.0;
        if (discountPolicy != null) {
            discount = discountPolicy.calculateDiscount(product, quantity);
        }

        BillItem item = new BillItem(product, quantity, discount);
        currentBill.addItem(item);
    }

    public synchronized void removeItem(int index) {
        currentBill.removeItem(index);
    }

    public synchronized void clearCart() {
        currentBill.clear();
    }

    public synchronized void applyOrderDiscount(TieredOrderDiscount orderDiscount) {
        if (orderDiscount != null) {
            double extra = orderDiscount.calculateOrderDiscount(currentBill.getSubtotal());
            currentBill.applyAdditionalOrderDiscount(extra);
        }
    }

    /**
     * Checkout Execution:
     * 1. Collect payment polymorphically
     * 2. Atomically deduct stock from inventory
     * 3. Finalize and persist sales record
     * 4. Generate & save receipt
     */
    public synchronized CheckoutResult checkout(Payable paymentMethod, String receiptDirectory,
                                                String storeName, String storeAddress, String storePhone)
            throws InsufficientStockException, IOException {

        if (currentBill.getItems().isEmpty()) {
            throw new IllegalStateException("Cart is empty. Add products before checking out.");
        }

        double totalAmount = currentBill.getGrandTotal();
        boolean paymentSuccess = paymentMethod.processPayment(totalAmount);

        if (!paymentSuccess) {
            throw new IllegalStateException("Payment was declined or insufficient tender provided.");
        }

        // Deduct stock for all items
        for (BillItem item : currentBill.getItems()) {
            inventoryService.deductStock(item.getProduct().getId(), item.getQuantity());
        }

        // Finalize Bill
        currentBill.finalizeBill(paymentMethod.getPaymentMode(), paymentMethod.getTransactionId());

        // Log into Sales Log CSV
        salesDAO.appendBill(currentBill);

        // Generate Receipt
        String receiptText = ReceiptFormatter.formatReceipt(currentBill, storeName, storeAddress, storePhone);

        // Save to file
        File savedFile = ReceiptFormatter.saveReceiptToFile(currentBill, receiptText, receiptDirectory);

        Bill finalized = this.currentBill;

        // Reset for next customer
        initNewBill(finalized.getCashierUsername(), "Walk-in Customer");

        return new CheckoutResult(finalized, receiptText, savedFile, paymentMethod.getConfirmationMessage());
    }

    /**
     * Value container for checkout response.
     */
    public static class CheckoutResult {
        private final Bill bill;
        private final String receiptText;
        private final File receiptFile;
        private final String message;

        public CheckoutResult(Bill bill, String receiptText, File receiptFile, String message) {
            this.bill = bill;
            this.receiptText = receiptText;
            this.receiptFile = receiptFile;
            this.message = message;
        }

        public Bill getBill() { return bill; }
        public String getReceiptText() { return receiptText; }
        public File getReceiptFile() { return receiptFile; }
        public String getMessage() { return message; }
    }
}
