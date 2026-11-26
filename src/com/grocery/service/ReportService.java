package com.grocery.service;

import com.grocery.dao.SalesDAO;
import com.grocery.model.SalesRecord;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service aggregating sales audits into Daily, Weekly, and Monthly analytical reports.
 */
public class ReportService {
    private final SalesDAO salesDAO;

    public ReportService(SalesDAO salesDAO) {
        this.salesDAO = salesDAO;
    }

    /**
     * Daily Summary aggregation report container.
     */
    public static class DailySummary {
        public LocalDate date;
        public int transactionCount;
        public double totalRevenue;
        public double totalTax;
        public double totalDiscounts;
        public double averageOrderValue;
        public Map<String, Double> paymentModeTotals = new LinkedHashMap<>();
        public Map<String, Integer> itemQuantities = new HashMap<>();
        public String topSellingItem = "None";
        public List<SalesRecord> records = new ArrayList<>();
    }

    public DailySummary getDailySummary(LocalDate date) {
        DailySummary summary = new DailySummary();
        summary.date = date;
        List<SalesRecord> records = salesDAO.getSalesForDate(date);
        summary.records = records;
        summary.transactionCount = records.size();

        double rev = 0.0;
        double tax = 0.0;
        double disc = 0.0;

        for (SalesRecord r : records) {
            rev += r.getGrandTotal();
            tax += r.getTax();
            disc += r.getDiscount();

            summary.paymentModeTotals.put(r.getPaymentMode(),
                    summary.paymentModeTotals.getOrDefault(r.getPaymentMode(), 0.0) + r.getGrandTotal());

            // Parse itemSummary (e.g. P101x2;P201x4)
            parseItems(r.getItemSummary(), summary.itemQuantities);
        }

        summary.totalRevenue = rev;
        summary.totalTax = tax;
        summary.totalDiscounts = disc;
        summary.averageOrderValue = summary.transactionCount > 0 ? (rev / summary.transactionCount) : 0.0;

        summary.topSellingItem = findTopItem(summary.itemQuantities);
        return summary;
    }

    /**
     * Weekly Aggregation container: summarizes 7 consecutive days.
     */
    public static class WeeklySummary {
        public LocalDate startDate;
        public LocalDate endDate;
        public int totalTransactions;
        public double totalRevenue;
        public double totalTax;
        public double totalDiscounts;
        public Map<LocalDate, Double> dailyRevenueTrend = new TreeMap<>();
        public Map<String, Integer> itemQuantities = new HashMap<>();
        public String topSellingItem = "None";
    }

    public WeeklySummary getWeeklySummary(LocalDate endDate) {
        LocalDate startDate = endDate.minusDays(6);
        WeeklySummary summary = new WeeklySummary();
        summary.startDate = startDate;
        summary.endDate = endDate;

        List<SalesRecord> records = salesDAO.getSalesBetween(startDate, endDate);
        summary.totalTransactions = records.size();

        // Initialize 7 days with zero
        for (int i = 0; i < 7; i++) {
            summary.dailyRevenueTrend.put(startDate.plusDays(i), 0.0);
        }

        double rev = 0.0;
        double tax = 0.0;
        double disc = 0.0;

        for (SalesRecord r : records) {
            LocalDate d = r.getTimestamp().toLocalDate();
            rev += r.getGrandTotal();
            tax += r.getTax();
            disc += r.getDiscount();

            summary.dailyRevenueTrend.put(d, summary.dailyRevenueTrend.getOrDefault(d, 0.0) + r.getGrandTotal());
            parseItems(r.getItemSummary(), summary.itemQuantities);
        }

        summary.totalRevenue = rev;
        summary.totalTax = tax;
        summary.totalDiscounts = disc;
        summary.topSellingItem = findTopItem(summary.itemQuantities);
        return summary;
    }

    /**
     * Monthly Aggregation container.
     */
    public static class MonthlySummary {
        public YearMonth yearMonth;
        public int totalTransactions;
        public double totalRevenue;
        public double totalTax;
        public double totalDiscounts;
        public Map<String, Double> paymentMethodTotals = new LinkedHashMap<>();
        public Map<String, Integer> itemQuantities = new HashMap<>();
        public List<Map.Entry<String, Integer>> topItems = new ArrayList<>();
    }

    public MonthlySummary getMonthlySummary(YearMonth ym) {
        MonthlySummary summary = new MonthlySummary();
        summary.yearMonth = ym;
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        List<SalesRecord> records = salesDAO.getSalesBetween(start, end);
        summary.totalTransactions = records.size();

        double rev = 0.0;
        double tax = 0.0;
        double disc = 0.0;

        for (SalesRecord r : records) {
            rev += r.getGrandTotal();
            tax += r.getTax();
            disc += r.getDiscount();

            summary.paymentMethodTotals.put(r.getPaymentMode(),
                    summary.paymentMethodTotals.getOrDefault(r.getPaymentMode(), 0.0) + r.getGrandTotal());

            parseItems(r.getItemSummary(), summary.itemQuantities);
        }

        summary.totalRevenue = rev;
        summary.totalTax = tax;
        summary.totalDiscounts = disc;

        summary.topItems = summary.itemQuantities.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(5)
                .collect(Collectors.toList());

        return summary;
    }

    private static void parseItems(String summaryText, Map<String, Integer> targetMap) {
        if (summaryText == null || summaryText.trim().isEmpty()) return;
        String[] tokens = summaryText.split(";");
        for (String t : tokens) {
            String[] pair = t.split("x");
            if (pair.length == 2) {
                String pid = pair[0].trim();
                try {
                    int qty = Integer.parseInt(pair[1].trim());
                    targetMap.put(pid, targetMap.getOrDefault(pid, 0) + qty);
                } catch (NumberFormatException ignored) {}
            }
        }
    }

    private static String findTopItem(Map<String, Integer> map) {
        return map.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> e.getKey() + " (" + e.getValue() + " units)")
                .orElse("None");
    }
}
