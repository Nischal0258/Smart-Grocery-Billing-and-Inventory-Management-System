package com.grocery.dao;

import com.grocery.model.Bill;
import com.grocery.model.BillItem;
import com.grocery.model.SalesRecord;
import com.grocery.util.DateHelper;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Data Access Object for sales audit logging and persistence.
 */
public class SalesDAO {
    private final File dataFile;
    private final List<SalesRecord> salesCache = new ArrayList<>();

    public SalesDAO(String filePath) {
        this.dataFile = new File(filePath);
        ensureFileExists();
        load();
    }

    private void ensureFileExists() {
        if (!dataFile.exists()) {
            File parent = dataFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            writeHeader();
        }
    }

    private void writeHeader() {
        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(dataFile), StandardCharsets.UTF_8))) {
            writer.println("billId,dateTime,cashierUsername,customerIdentifier,itemSummary,subtotal,tax,discount,grandTotal,paymentMode,transactionId");
        } catch (IOException e) {
            System.err.println("Failed to initialize sales_log.csv: " + e.getMessage());
        }
    }

    public synchronized void load() {
        salesCache.clear();
        if (!dataFile.exists()) return;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(dataFile), StandardCharsets.UTF_8))) {
            String line;
            boolean isHeader = true;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                String[] p = line.split(",", -1);
                if (p.length < 11) continue;

                String billId = p[0].trim();
                LocalDateTime dt = DateHelper.parseDateTime(p[1].trim());
                String cashier = p[2].trim();
                String customer = p[3].trim();
                String itemSummary = p[4].trim();
                double subtotal = Double.parseDouble(p[5].trim());
                double tax = Double.parseDouble(p[6].trim());
                double discount = Double.parseDouble(p[7].trim());
                double grandTotal = Double.parseDouble(p[8].trim());
                String mode = p[9].trim();
                String txnId = p[10].trim();

                salesCache.add(new SalesRecord(billId, dt, cashier, customer, itemSummary,
                        subtotal, tax, discount, grandTotal, mode, txnId));
            }
        } catch (Exception e) {
            System.err.println("Error reading sales_log.csv: " + e.getMessage());
        }
    }

    public synchronized void appendBill(Bill bill) {
        if (bill == null) return;

        StringBuilder summaryBuilder = new StringBuilder();
        for (int i = 0; i < bill.getItems().size(); i++) {
            BillItem item = bill.getItems().get(i);
            summaryBuilder.append(item.getProduct().getId())
                    .append("x")
                    .append(item.getQuantity());
            if (i < bill.getItems().size() - 1) {
                summaryBuilder.append(";");
            }
        }
        String summary = summaryBuilder.toString();

        SalesRecord record = new SalesRecord(
                bill.getBillId(),
                bill.getTimestamp(),
                bill.getCashierUsername(),
                bill.getCustomerIdentifier(),
                summary,
                bill.getSubtotal(),
                bill.getTotalTax(),
                bill.getTotalDiscount(),
                bill.getGrandTotal(),
                bill.getPaymentMode(),
                bill.getTransactionId()
        );

        salesCache.add(record);

        // Append to file
        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(dataFile, true), StandardCharsets.UTF_8))) {
            writer.printf("%s,%s,%s,%s,%s,%.2f,%.2f,%.2f,%.2f,%s,%s%n",
                    record.getBillId(),
                    DateHelper.formatDateTime(record.getTimestamp()),
                    record.getCashierUsername(),
                    record.getCustomerIdentifier(),
                    record.getItemSummary(),
                    record.getSubtotal(),
                    record.getTax(),
                    record.getDiscount(),
                    record.getGrandTotal(),
                    record.getPaymentMode(),
                    record.getTransactionId());
        } catch (IOException e) {
            System.err.println("Failed to append transaction to sales_log.csv: " + e.getMessage());
        }
    }

    public synchronized List<SalesRecord> getAllSales() {
        return new ArrayList<>(salesCache);
    }

    public synchronized List<SalesRecord> getSalesForDate(LocalDate date) {
        return salesCache.stream()
                .filter(s -> s.getTimestamp().toLocalDate().equals(date))
                .collect(Collectors.toList());
    }

    public synchronized List<SalesRecord> getSalesBetween(LocalDate start, LocalDate end) {
        return salesCache.stream()
                .filter(s -> {
                    LocalDate d = s.getTimestamp().toLocalDate();
                    return !d.isBefore(start) && !d.isAfter(end);
                })
                .collect(Collectors.toList());
    }
}
