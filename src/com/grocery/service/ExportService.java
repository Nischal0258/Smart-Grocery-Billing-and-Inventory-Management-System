package com.grocery.service;

import com.grocery.model.SalesRecord;
import com.grocery.util.DateHelper;

import javax.swing.*;
import javax.swing.table.TableModel;
import java.awt.Desktop;
import java.io.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Service for exporting reports to CSV and HTML formats.
 * HTML files can be opened in browser and printed to PDF (zero dependencies).
 */
public class ExportService {

    private static final String REPORTS_DIR = "reports";
    private static final DateTimeFormatter FILE_DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter FILE_DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    /**
     * Ensures the reports directory exists.
     */
    private static File getReportsDir() {
        File dir = new File(REPORTS_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    // ==================== CSV EXPORTS ====================

    /**
     * Exports daily summary to CSV.
     */
    public File exportDailyToCsv(ReportService.DailySummary summary, File targetDir) throws IOException {
        if (targetDir == null) targetDir = getReportsDir();
        String filename = "Daily_Report_" + summary.date.format(FILE_DATE_FMT) + ".csv";
        File file = new File(targetDir, filename);

        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            // Header section
            pw.println("Report Type,Daily Sales Summary");
            pw.println("Date," + summary.date.format(FILE_DATE_FMT));
            pw.println("Generated," + LocalDate.now().format(FILE_DATETIME_FMT));
            pw.println();

            // KPIs
            pw.println("KPI,Value");
            pw.println("Gross Revenue (₹)," + String.format("%.2f", summary.totalRevenue));
            pw.println("GST Collected (₹)," + String.format("%.2f", summary.totalTax));
            pw.println("Discounts Given (₹)," + String.format("%.2f", summary.totalDiscounts));
            pw.println("Transactions," + summary.transactionCount);
            pw.println("Average Order Value (₹)," + String.format("%.2f", summary.averageOrderValue));
            pw.println("Top Selling Item," + summary.topSellingItem);
            pw.println();

            // Payment mode breakdown
            pw.println("Payment Mode,Revenue (₹)");
            for (Map.Entry<String, Double> entry : summary.paymentModeTotals.entrySet()) {
                pw.println(entry.getKey() + "," + String.format("%.2f", entry.getValue()));
            }
            pw.println();

            // Item quantities
            pw.println("Product ID,Quantity Sold");
            for (Map.Entry<String, Integer> entry : summary.itemQuantities.entrySet()) {
                pw.println(entry.getKey() + "," + entry.getValue());
            }
            pw.println();

            // Transaction details
            pw.println("Invoice #,Timestamp,Cashier,Items Sold,Subtotal (₹),Tax (₹),Discount (₹),Total (₹),Tender,Reference");
            for (SalesRecord r : summary.records) {
                pw.println(escapeCsv(r.getBillId()) + "," +
                        escapeCsv(DateHelper.formatDisplay(r.getTimestamp())) + "," +
                        escapeCsv(r.getCashierUsername()) + "," +
                        escapeCsv(r.getItemSummary()) + "," +
                        String.format("%.2f", r.getSubtotal()) + "," +
                        String.format("%.2f", r.getTax()) + "," +
                        String.format("%.2f", r.getDiscount()) + "," +
                        String.format("%.2f", r.getGrandTotal()) + "," +
                        escapeCsv(r.getPaymentMode()) + "," +
                        escapeCsv(r.getTransactionId()));
            }
        }
        return file;
    }

    /**
     * Exports weekly summary to CSV.
     */
    public File exportWeeklyToCsv(ReportService.WeeklySummary summary, File targetDir) throws IOException {
        if (targetDir == null) targetDir = getReportsDir();
        String filename = "Weekly_Report_" + summary.startDate.format(FILE_DATE_FMT) + "_to_" + summary.endDate.format(FILE_DATE_FMT) + ".csv";
        File file = new File(targetDir, filename);

        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            pw.println("Report Type,Weekly Aggregation (7-Day)");
            pw.println("Start Date," + summary.startDate.format(FILE_DATE_FMT));
            pw.println("End Date," + summary.endDate.format(FILE_DATE_FMT));
            pw.println("Generated," + LocalDate.now().format(FILE_DATETIME_FMT));
            pw.println();

            pw.println("KPI,Value");
            pw.println("7-Day Total Revenue (₹)," + String.format("%.2f", summary.totalRevenue));
            pw.println("7-Day Total Tax (₹)," + String.format("%.2f", summary.totalTax));
            pw.println("7-Day Total Discounts (₹)," + String.format("%.2f", summary.totalDiscounts));
            pw.println("7-Day Orders," + summary.totalTransactions);
            pw.println("7-Day Top Item," + summary.topSellingItem);
            pw.println();

            pw.println("Date,Day of Week,Daily Gross Revenue (₹)");
            for (Map.Entry<LocalDate, Double> entry : summary.dailyRevenueTrend.entrySet()) {
                pw.println(entry.getKey().format(FILE_DATE_FMT) + "," +
                        entry.getKey().getDayOfWeek().name() + "," +
                        String.format("%.2f", entry.getValue()));
            }
            pw.println();

            pw.println("Product ID,Quantity Sold (7-Day)");
            for (Map.Entry<String, Integer> entry : summary.itemQuantities.entrySet()) {
                pw.println(entry.getKey() + "," + entry.getValue());
            }
        }
        return file;
    }

    /**
     * Exports monthly summary to CSV.
     */
    public File exportMonthlyToCsv(ReportService.MonthlySummary summary, File targetDir) throws IOException {
        if (targetDir == null) targetDir = getReportsDir();
        String filename = "Monthly_Report_" + summary.yearMonth.format(DateTimeFormatter.ofPattern("yyyy-MM")) + ".csv";
        File file = new File(targetDir, filename);

        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            pw.println("Report Type,Monthly Performance");
            pw.println("Month," + summary.yearMonth.toString());
            pw.println("Generated," + LocalDate.now().format(FILE_DATETIME_FMT));
            pw.println();

            pw.println("KPI,Value");
            pw.println("Month-To-Date Revenue (₹)," + String.format("%.2f", summary.totalRevenue));
            pw.println("Month-To-Date Tax (₹)," + String.format("%.2f", summary.totalTax));
            pw.println("Month-To-Date Discounts (₹)," + String.format("%.2f", summary.totalDiscounts));
            pw.println("Total Month Invoices," + summary.totalTransactions);
            pw.println();

            pw.println("Payment Tender Mode,Revenue Settled (₹)");
            for (Map.Entry<String, Double> entry : summary.paymentMethodTotals.entrySet()) {
                pw.println(entry.getKey() + "," + String.format("%.2f", entry.getValue()));
            }
            pw.println();

            pw.println("Rank,Product ID,Quantity Sold");
            int rank = 1;
            for (Map.Entry<String, Integer> entry : summary.topItems) {
                pw.println(rank++ + "," + entry.getKey() + "," + entry.getValue());
            }
        }
        return file;
    }

    /**
     * Exports any JTable to CSV.
     */
    public File exportTableToCsv(JTable table, String filename, File targetDir) throws IOException {
        if (targetDir == null) targetDir = getReportsDir();
        File file = new File(targetDir, filename);

        TableModel model = table.getModel();

        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            // Header row
            for (int c = 0; c < model.getColumnCount(); c++) {
                if (c > 0) pw.print(",");
                String header = "";
                if (table.getTableHeader() != null) {
                    header = table.getTableHeader().getColumnModel().getColumn(c).getHeaderValue().toString();
                } else {
                    header = "Col" + c;
                }
                pw.print(escapeCsv(header));
            }
            pw.println();

            // Data rows
            for (int r = 0; r < model.getRowCount(); r++) {
                for (int c = 0; c < model.getColumnCount(); c++) {
                    if (c > 0) pw.print(",");
                    Object val = model.getValueAt(r, c);
                    pw.print(escapeCsv(val != null ? val.toString() : ""));
                }
                pw.println();
            }
        }
        return file;
    }

    // ==================== HTML EXPORTS (for PDF via browser print) ====================

    /**
     * Exports daily summary to HTML (can be opened in browser and printed to PDF).
     * This is the recommended zero-dependency approach for PDF generation.
     */
    public File exportDailyToHtml(ReportService.DailySummary summary, File targetDir) throws IOException {
        if (targetDir == null) targetDir = getReportsDir();
        String filename = "Daily_Report_" + summary.date.format(FILE_DATE_FMT) + ".html";
        File file = new File(targetDir, filename);

        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            pw.println("<!DOCTYPE html>");
            pw.println("<html><head><meta charset='UTF-8'><title>Daily Sales Report</title>");
            pw.println("<style>");
            pw.println("body { font-family: 'Segoe UI', Arial, sans-serif; margin: 20px; color: #333; }");
            pw.println(".header { text-align: center; border-bottom: 2px solid #182B49; padding-bottom: 10px; margin-bottom: 20px; }");
            pw.println(".company { font-size: 24px; font-weight: bold; color: #182B49; }");
            pw.println(".subtitle { color: #666; margin-top: 5px; }");
            pw.println(".section { margin-bottom: 20px; }");
            pw.println(".section h2 { color: #182B49; border-bottom: 1px solid #ddd; padding-bottom: 5px; }");
            pw.println(".kpi-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 15px; margin-bottom: 20px; }");
            pw.println(".kpi-card { background: #f8f9fa; border: 1px solid #dee2e6; border-radius: 8px; padding: 15px; }");
            pw.println(".kpi-label { font-size: 12px; color: #6c757d; text-transform: uppercase; }");
            pw.println(".kpi-value { font-size: 18px; font-weight: bold; color: #212529; margin-top: 5px; }");
            pw.println(".success { color: #28a745; } .info { color: #007bff; } .warning { color: #ffc107; } .secondary { color: #6c757d; } .purple { color: #6f42c1; }");
            pw.println("table { width: 100%; border-collapse: collapse; margin-top: 10px; font-size: 12px; }");
            pw.println("th, td { border: 1px solid #dee2e6; padding: 8px; text-align: left; }");
            pw.println("th { background: #182B49; color: white; }");
            pw.println("tr:nth-child(even) { background: #f8f9fa; }");
            pw.println(".footer { margin-top: 30px; text-align: center; color: #6c757d; font-size: 11px; }");
            pw.println("@media print { .no-print { display: none; } }");
            pw.println("</style></head><body>");

            pw.println("<div class='header'>");
            pw.println("<div class='company'>SMART GROCERY SUPERMART</div>");
            pw.println("<div class='subtitle'>Daily Sales Summary - " + summary.date.format(FILE_DATE_FMT) + "</div>");
            pw.println("<div class='subtitle'>Generated: " + LocalDate.now().format(FILE_DATETIME_FMT) + "</div>");
            pw.println("</div>");

            // KPIs
            pw.println("<div class='section'><h2>Key Performance Indicators</h2>");
            pw.println("<div class='kpi-grid'>");
            addKpiCardHtml(pw, "Gross Revenue", "₹" + String.format("%.2f", summary.totalRevenue), "success");
            addKpiCardHtml(pw, "GST Collected", "₹" + String.format("%.2f", summary.totalTax), "info");
            addKpiCardHtml(pw, "Discounts Given", "₹" + String.format("%.2f", summary.totalDiscounts), "warning");
            addKpiCardHtml(pw, "Transactions", String.valueOf(summary.transactionCount), "secondary");
            addKpiCardHtml(pw, "Avg Order Value", "₹" + String.format("%.2f", summary.averageOrderValue), "info");
            addKpiCardHtml(pw, "Top Selling Item", summary.topSellingItem, "purple");
            pw.println("</div></div>");

            // Payment modes
            pw.println("<div class='section'><h2>Payment Mode Breakdown</h2>");
            pw.println("<table><thead><tr><th>Payment Mode</th><th>Revenue (₹)</th></tr></thead><tbody>");
            for (Map.Entry<String, Double> entry : summary.paymentModeTotals.entrySet()) {
                pw.println("<tr><td>" + escapeHtml(entry.getKey()) + "</td><td>₹" + String.format("%.2f", entry.getValue()) + "</td></tr>");
            }
            pw.println("</tbody></table></div>");

            // Transactions
            pw.println("<div class='section'><h2>Transaction Details (" + summary.records.size() + " transactions)</h2>");
            pw.println("<table><thead><tr>");
            String[] txnHeaders = {"Invoice #", "Timestamp", "Cashier", "Items Sold", "Subtotal (₹)", "Tax (₹)", "Discount (₹)", "Total (₹)", "Tender", "Reference"};
            for (String h : txnHeaders) pw.println("<th>" + h + "</th>");
            pw.println("</tr></thead><tbody>");
            for (SalesRecord r : summary.records) {
                pw.println("<tr>");
                pw.println("<td>" + escapeHtml(r.getBillId()) + "</td>");
                pw.println("<td>" + escapeHtml(DateHelper.formatDisplay(r.getTimestamp())) + "</td>");
                pw.println("<td>" + escapeHtml(r.getCashierUsername()) + "</td>");
                pw.println("<td>" + escapeHtml(r.getItemSummary()) + "</td>");
                pw.println("<td>₹" + String.format("%.2f", r.getSubtotal()) + "</td>");
                pw.println("<td>₹" + String.format("%.2f", r.getTax()) + "</td>");
                pw.println("<td>₹" + String.format("%.2f", r.getDiscount()) + "</td>");
                pw.println("<td>₹" + String.format("%.2f", r.getGrandTotal()) + "</td>");
                pw.println("<td>" + escapeHtml(r.getPaymentMode()) + "</td>");
                pw.println("<td>" + escapeHtml(r.getTransactionId()) + "</td>");
                pw.println("</tr>");
            }
            pw.println("</tbody></table></div>");

            pw.println("<div class='footer'>Generated by Smart Grocery Billing & Inventory Management System | GCET PBL</div>");
            pw.println("</body></html>");
        }
        return file;
    }

    /**
     * Exports weekly summary to HTML.
     */
    public File exportWeeklyToHtml(ReportService.WeeklySummary summary, File targetDir) throws IOException {
        if (targetDir == null) targetDir = getReportsDir();
        String filename = "Weekly_Report_" + summary.startDate.format(FILE_DATE_FMT) + "_to_" + summary.endDate.format(FILE_DATE_FMT) + ".html";
        File file = new File(targetDir, filename);

        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            pw.println("<!DOCTYPE html>");
            pw.println("<html><head><meta charset='UTF-8'><title>Weekly Sales Report</title>");
            pw.println("<style>");
            pw.println("body { font-family: 'Segoe UI', Arial, sans-serif; margin: 20px; color: #333; }");
            pw.println(".header { text-align: center; border-bottom: 2px solid #182B49; padding-bottom: 10px; margin-bottom: 20px; }");
            pw.println(".company { font-size: 24px; font-weight: bold; color: #182B49; }");
            pw.println(".subtitle { color: #666; margin-top: 5px; }");
            pw.println(".section { margin-bottom: 20px; }");
            pw.println(".section h2 { color: #182B49; border-bottom: 1px solid #ddd; padding-bottom: 5px; }");
            pw.println(".kpi-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 15px; margin-bottom: 20px; }");
            pw.println(".kpi-card { background: #f8f9fa; border: 1px solid #dee2e6; border-radius: 8px; padding: 15px; }");
            pw.println(".kpi-label { font-size: 12px; color: #6c757d; text-transform: uppercase; }");
            pw.println(".kpi-value { font-size: 18px; font-weight: bold; color: #212529; margin-top: 5px; }");
            pw.println(".success { color: #28a745; } .info { color: #007bff; } .warning { color: #ffc107; } .secondary { color: #6c757d; } .purple { color: #6f42c1; }");
            pw.println("table { width: 100%; border-collapse: collapse; margin-top: 10px; font-size: 12px; }");
            pw.println("th, td { border: 1px solid #dee2e6; padding: 8px; text-align: left; }");
            pw.println("th { background: #182B49; color: white; }");
            pw.println("tr:nth-child(even) { background: #f8f9fa; }");
            pw.println(".footer { margin-top: 30px; text-align: center; color: #6c757d; font-size: 11px; }");
            pw.println("@media print { .no-print { display: none; } }");
            pw.println("</style></head><body>");

            pw.println("<div class='header'>");
            pw.println("<div class='company'>SMART GROCERY SUPERMART</div>");
            pw.println("<div class='subtitle'>Weekly Aggregation (7-Day) - " + summary.startDate.format(FILE_DATE_FMT) + " to " + summary.endDate.format(FILE_DATE_FMT) + "</div>");
            pw.println("<div class='subtitle'>Generated: " + LocalDate.now().format(FILE_DATETIME_FMT) + "</div>");
            pw.println("</div>");

            pw.println("<div class='section'><h2>7-Day Summary</h2>");
            pw.println("<div class='kpi-grid'>");
            addKpiCardHtml(pw, "Total Revenue", "₹" + String.format("%.2f", summary.totalRevenue), "success");
            addKpiCardHtml(pw, "Total Tax", "₹" + String.format("%.2f", summary.totalTax), "info");
            addKpiCardHtml(pw, "Total Discounts", "₹" + String.format("%.2f", summary.totalDiscounts), "warning");
            addKpiCardHtml(pw, "Total Orders", String.valueOf(summary.totalTransactions), "secondary");
            addKpiCardHtml(pw, "Top Item", summary.topSellingItem, "purple");
            pw.println("</div></div>");

            pw.println("<div class='section'><h2>Daily Revenue Trend</h2>");
            pw.println("<table><thead><tr><th>Date</th><th>Day</th><th>Revenue (₹)</th></tr></thead><tbody>");
            for (Map.Entry<LocalDate, Double> entry : summary.dailyRevenueTrend.entrySet()) {
                pw.println("<tr><td>" + entry.getKey().format(FILE_DATE_FMT) + "</td><td>" + entry.getKey().getDayOfWeek().name() + "</td><td>₹" + String.format("%.2f", entry.getValue()) + "</td></tr>");
            }
            pw.println("</tbody></table></div>");

            pw.println("<div class='section'><h2>Item Quantities (7-Day)</h2>");
            pw.println("<table><thead><tr><th>Product ID</th><th>Quantity Sold</th></tr></thead><tbody>");
            for (Map.Entry<String, Integer> entry : summary.itemQuantities.entrySet()) {
                pw.println("<tr><td>" + escapeHtml(entry.getKey()) + "</td><td>" + entry.getValue() + "</td></tr>");
            }
            pw.println("</tbody></table></div>");

            pw.println("<div class='footer'>Generated by Smart Grocery Billing & Inventory Management System | GCET PBL</div>");
            pw.println("</body></html>");
        }
        return file;
    }

    /**
     * Exports monthly summary to HTML.
     */
    public File exportMonthlyToHtml(ReportService.MonthlySummary summary, File targetDir) throws IOException {
        if (targetDir == null) targetDir = getReportsDir();
        String filename = "Monthly_Report_" + summary.yearMonth.format(DateTimeFormatter.ofPattern("yyyy-MM")) + ".html";
        File file = new File(targetDir, filename);

        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            pw.println("<!DOCTYPE html>");
            pw.println("<html><head><meta charset='UTF-8'><title>Monthly Sales Report</title>");
            pw.println("<style>");
            pw.println("body { font-family: 'Segoe UI', Arial, sans-serif; margin: 20px; color: #333; }");
            pw.println(".header { text-align: center; border-bottom: 2px solid #182B49; padding-bottom: 10px; margin-bottom: 20px; }");
            pw.println(".company { font-size: 24px; font-weight: bold; color: #182B49; }");
            pw.println(".subtitle { color: #666; margin-top: 5px; }");
            pw.println(".section { margin-bottom: 20px; }");
            pw.println(".section h2 { color: #182B49; border-bottom: 1px solid #ddd; padding-bottom: 5px; }");
            pw.println(".kpi-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 15px; margin-bottom: 20px; }");
            pw.println(".kpi-card { background: #f8f9fa; border: 1px solid #dee2e6; border-radius: 8px; padding: 15px; }");
            pw.println(".kpi-label { font-size: 12px; color: #6c757d; text-transform: uppercase; }");
            pw.println(".kpi-value { font-size: 18px; font-weight: bold; color: #212529; margin-top: 5px; }");
            pw.println(".success { color: #28a745; } .info { color: #007bff; } .warning { color: #ffc107; } .secondary { color: #6c757d; } .purple { color: #6f42c1; }");
            pw.println("table { width: 100%; border-collapse: collapse; margin-top: 10px; font-size: 12px; }");
            pw.println("th, td { border: 1px solid #dee2e6; padding: 8px; text-align: left; }");
            pw.println("th { background: #182B49; color: white; }");
            pw.println("tr:nth-child(even) { background: #f8f9fa; }");
            pw.println(".footer { margin-top: 30px; text-align: center; color: #6c757d; font-size: 11px; }");
            pw.println("@media print { .no-print { display: none; } }");
            pw.println("</style></head><body>");

            pw.println("<div class='header'>");
            pw.println("<div class='company'>SMART GROCERY SUPERMART</div>");
            pw.println("<div class='subtitle'>Monthly Performance - " + summary.yearMonth.toString() + "</div>");
            pw.println("<div class='subtitle'>Generated: " + LocalDate.now().format(FILE_DATETIME_FMT) + "</div>");
            pw.println("</div>");

            pw.println("<div class='section'><h2>Month-To-Date Summary</h2>");
            pw.println("<div class='kpi-grid'>");
            addKpiCardHtml(pw, "Total Revenue", "₹" + String.format("%.2f", summary.totalRevenue), "success");
            addKpiCardHtml(pw, "Total Tax", "₹" + String.format("%.2f", summary.totalTax), "info");
            addKpiCardHtml(pw, "Total Discounts", "₹" + String.format("%.2f", summary.totalDiscounts), "warning");
            addKpiCardHtml(pw, "Total Invoices", String.valueOf(summary.totalTransactions), "secondary");
            pw.println("</div></div>");

            pw.println("<div class='section'><h2>Top 5 Fast-Moving Items</h2>");
            pw.println("<table><thead><tr><th>Rank</th><th>Product ID</th><th>Quantity Sold</th></tr></thead><tbody>");
            int rank = 1;
            for (Map.Entry<String, Integer> entry : summary.topItems) {
                pw.println("<tr><td>" + rank++ + "</td><td>" + escapeHtml(entry.getKey()) + "</td><td>" + entry.getValue() + "</td></tr>");
            }
            pw.println("</tbody></table></div>");

            pw.println("<div class='section'><h2>Revenue by Tender Channel</h2>");
            pw.println("<table><thead><tr><th>Payment Mode</th><th>Revenue (₹)</th></tr></thead><tbody>");
            for (Map.Entry<String, Double> entry : summary.paymentMethodTotals.entrySet()) {
                pw.println("<tr><td>" + escapeHtml(entry.getKey()) + "</td><td>₹" + String.format("%.2f", entry.getValue()) + "</td></tr>");
            }
            pw.println("</tbody></table></div>");

            pw.println("<div class='footer'>Generated by Smart Grocery Billing & Inventory Management System | GCET PBL</div>");
            pw.println("</body></html>");
        }
        return file;
    }

    private void addKpiCardHtml(PrintWriter pw, String label, String value, String colorClass) {
        pw.println("<div class='kpi-card'>");
        pw.println("<div class='kpi-label'>" + escapeHtml(label) + "</div>");
        pw.println("<div class='kpi-value " + colorClass + "'>" + escapeHtml(value) + "</div>");
        pw.println("</div>");
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        String result = s;
        result = result.replace("&", "&");
        result = result.replace("<", "<");
        result = result.replace(">", ">");
        result = result.replace("\"", "\u0026quot;");
        result = result.replace("'", "\u0026apos;");
        return result;
    }

    // ==================== PDF EXPORT (via HTML + Print) ====================

    /**
     * Exports daily summary - generates HTML file that can be printed to PDF from browser.
     * For true programmatic PDF, use CSV export and convert, or use external library (iText).
     */
    public File exportDailyToPdf(ReportService.DailySummary summary, File targetDir) throws IOException {
        // Generate HTML instead - user can open in browser and print to PDF
        File htmlFile = exportDailyToHtml(summary, targetDir);
        return htmlFile;
    }

    /**
     * Exports weekly summary - generates HTML file.
     */
    public File exportWeeklyToPdf(ReportService.WeeklySummary summary, File targetDir) throws IOException {
        return exportWeeklyToHtml(summary, targetDir);
    }

    /**
     * Exports monthly summary - generates HTML file.
     */
    public File exportMonthlyToPdf(ReportService.MonthlySummary summary, File targetDir) throws IOException {
        return exportMonthlyToHtml(summary, targetDir);
    }

    /**
     * Escapes a string for CSV (wraps in quotes if contains comma, quote, or newline).
     */
    private String escapeCsv(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    /**
     * Opens the containing folder in system file explorer.
     */
    public static void openContainingFolder(File file) {
        try {
            if (file.exists()) {
                Desktop.getDesktop().open(file.getParentFile());
            }
        } catch (IOException ignored) {}
    }
}