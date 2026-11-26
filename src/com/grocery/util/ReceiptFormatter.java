package com.grocery.util;

import com.grocery.model.Bill;
import com.grocery.model.BillItem;

import java.awt.*;
import java.awt.print.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

/**
 * Utility responsible for formatting, exporting, and printing customer receipts.
 */
public final class ReceiptFormatter {

    private ReceiptFormatter() {}

    public static String formatReceipt(Bill bill, String storeName, String storeAddress, String storeContact) {
        StringBuilder sb = new StringBuilder();
        String line = "========================================================\n";
        String dash = "--------------------------------------------------------\n";

        sb.append(line);
        sb.append(centerText(storeName, 56)).append("\n");
        sb.append(centerText(storeAddress, 56)).append("\n");
        sb.append(centerText("Phone: " + storeContact + " | GSTIN: 36ABCDE1234F1Z5", 56)).append("\n");
        sb.append(line);

        sb.append(String.format("Invoice No : %-20s Date: %s\n",
                bill.getBillId(), DateHelper.formatDisplay(bill.getTimestamp())));
        sb.append(String.format("Cashier    : %-20s Customer: %s\n",
                bill.getCashierUsername(), bill.getCustomerIdentifier()));
        sb.append(dash);

        sb.append(String.format("%-18s %4s %8s %7s %6s %9s\n",
                "Item", "Qty", "Rate", "Tax", "Disc", "Total"));
        sb.append(dash);

        for (BillItem item : bill.getItems()) {
            String name = item.getProduct().getName();
            if (name.length() > 18) {
                name = name.substring(0, 15) + "...";
            }
            sb.append(String.format("%-18s %4d %8.2f %7.2f %6.2f %9.2f\n",
                    name,
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getTaxAmount(),
                    item.getDiscountAmount(),
                    item.getLineTotal()));
        }
        sb.append(dash);

        sb.append(String.format("%-38s : Rs. %10.2f\n", "Subtotal", bill.getSubtotal()));
        sb.append(String.format("%-38s : Rs. %10.2f\n", "Total Taxes (GST)", bill.getTotalTax()));
        sb.append(String.format("%-38s : Rs. -%9.2f\n", "Discounts Applied", bill.getTotalDiscount()));
        sb.append(line);
        sb.append(String.format("%-38s : Rs. %10.2f\n", "GRAND TOTAL", bill.getGrandTotal()));
        sb.append(line);

        sb.append(String.format("Payment Mode: %-15s Ref: %s\n",
                bill.getPaymentMode(),
                bill.getTransactionId() != null ? bill.getTransactionId() : "N/A"));
        sb.append(line);
        sb.append(centerText("Thank you for shopping with us!", 56)).append("\n");
        sb.append(centerText("*** Please visit again ***", 56)).append("\n");
        sb.append(line);

        return sb.toString();
    }

    private static String centerText(String text, int width) {
        if (text == null) return "";
        if (text.length() >= width) return text;
        int padding = (width - text.length()) / 2;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < padding; i++) sb.append(" ");
        sb.append(text);
        return sb.toString();
    }

    /**
     * Saves receipt text to a timestamped file in the given directory.
     * @return The absolute path of the saved file
     */
    public static File saveReceiptToFile(Bill bill, String receiptText, String directoryPath) throws IOException {
        File dir = new File(directoryPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        String filename = String.format("RECEIPT_%s_%s.txt",
                bill.getBillId(),
                bill.getTimestamp().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")));
        File targetFile = new File(dir, filename);

        try (OutputStreamWriter writer = new OutputStreamWriter(
                new FileOutputStream(targetFile), StandardCharsets.UTF_8)) {
            writer.write(receiptText);
        }
        return targetFile;
    }

    /**
     * Sends the receipt text directly to the system print dialog.
     */
    public static boolean printReceipt(String receiptText) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setPrintable((graphics, pageFormat, pageIndex) -> {
            if (pageIndex > 0) return Printable.NO_SUCH_PAGE;

            Graphics2D g2d = (Graphics2D) graphics;
            g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
            g2d.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 9));

            String[] lines = receiptText.split("\n");
            int y = 20;
            for (String l : lines) {
                g2d.drawString(l, 10, y);
                y += 12;
            }
            return Printable.PAGE_EXISTS;
        });

        if (job.printDialog()) {
            try {
                job.print();
                return true;
            } catch (PrinterException e) {
                System.err.println("Printing error: " + e.getMessage());
                return false;
            }
        }
        return false;
    }
}
