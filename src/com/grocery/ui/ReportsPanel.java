package com.grocery.ui;

import com.grocery.model.SalesRecord;
import com.grocery.service.ExportService;
import com.grocery.service.ReportService;
import com.grocery.service.StockAlertEvent;
import com.grocery.service.StockAlertListener;
import com.grocery.util.DateHelper;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Analytical reporting screen providing Daily Summaries,
 * Weekly rolling aggregates, and Monthly sales distributions.
 */
public class ReportsPanel extends JPanel implements StockAlertListener {
    private final ReportService reportService;
    private final ExportService exportService = new ExportService();

    // Daily View Components
    private JLabel dailyRevLabel;
    private JLabel dailyTaxLabel;
    private JLabel dailyDiscLabel;
    private JLabel dailyCountLabel;
    private JLabel dailyTopLabel;
    private DefaultTableModel dailyTableModel;
    private JTable dailyTable;

    // Weekly View Components
    private JLabel weeklyRevLabel;
    private JLabel weeklyCountLabel;
    private JLabel weeklyTopLabel;
    private DefaultTableModel weeklyTableModel;
    private JTable weeklyTable;

    // Monthly View Components
    private JLabel monthlyRevLabel;
    private JLabel monthlyCountLabel;
    private DefaultTableModel monthlyTopMoversModel;
    private JTable monthlyTopMoversTable;
    private DefaultTableModel monthlyPaymentModel;
    private JTable monthlyPaymentTable;

    // Non-blocking alert toast
    private JWindow alertToast;
    private Timer toastTimer;

    public ReportsPanel(ReportService reportService) {
        this.reportService = reportService;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        initUI();
        refreshAllReports();
    }

    private void initUI() {
        JTabbedPane reportTabs = new JTabbedPane();
        reportTabs.addTab("Daily Sales Summary", createDailyPanel());
        reportTabs.addTab("Weekly Aggregation (7-Day)", createWeeklyPanel());
        reportTabs.addTab("Monthly Performance", createMonthlyPanel());

        add(reportTabs, BorderLayout.CENTER);
    }

    // 1. Daily Summary Panel
    private JPanel createDailyPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));

        // Top Controls
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        JButton refreshBtn = new JButton("Refresh Today");
        refreshBtn.addActionListener(e -> refreshDailyReport());
        JButton exportCsvBtn = new JButton("Export CSV");
        exportCsvBtn.addActionListener(this::exportDailyCsv);
        JButton exportPdfBtn = new JButton("Export PDF");
        exportPdfBtn.addActionListener(this::exportDailyPdf);
        JButton exportTableCsvBtn = new JButton("Export Table CSV");
        exportTableCsvBtn.addActionListener(this::exportDailyTableCsv);
        top.add(new JLabel("Report Horizon: Current Trading Day (" + DateHelper.formatDate(LocalDate.now()) + ")"));
        top.add(refreshBtn);
        top.add(exportCsvBtn);
        top.add(exportPdfBtn);
        top.add(exportTableCsvBtn);
        panel.add(top, BorderLayout.NORTH);

        // KPI Cards Panel
        JPanel kpiGrid = new JPanel(new GridLayout(1, 5, 8, 8));
        dailyRevLabel = createKPICard(kpiGrid, "Gross Revenue", "₹0.00", new Color(40, 167, 69));
        dailyTaxLabel = createKPICard(kpiGrid, "GST Collected", "₹0.00", new Color(0, 123, 255));
        dailyDiscLabel = createKPICard(kpiGrid, "Discounts Given", "₹0.00", new Color(255, 153, 0));
        dailyCountLabel = createKPICard(kpiGrid, "Transactions", "0", new Color(108, 117, 125));
        dailyTopLabel = createKPICard(kpiGrid, "Top Mover", "None", new Color(111, 66, 193));
        panel.add(kpiGrid, BorderLayout.NORTH);

        // Transactions Table
        String[] cols = {"Invoice #", "Timestamp", "Cashier", "Items Sold", "Subtotal", "Tax", "Disc", "Total", "Tender", "Ref"};
        dailyTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        dailyTable = new JTable(dailyTableModel);
        dailyTable.setRowHeight(24);
        panel.add(new JScrollPane(dailyTable), BorderLayout.CENTER);

        return panel;
    }

    // 2. Weekly Aggregation Panel
    private JPanel createWeeklyPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        JButton refreshBtn = new JButton("Refresh 7-Day Window");
        refreshBtn.addActionListener(e -> refreshWeeklyReport());
        JButton exportCsvBtn = new JButton("Export CSV");
        exportCsvBtn.addActionListener(this::exportWeeklyCsv);
        JButton exportPdfBtn = new JButton("Export PDF");
        exportPdfBtn.addActionListener(this::exportWeeklyPdf);
        JButton exportTableCsvBtn = new JButton("Export Table CSV");
        exportTableCsvBtn.addActionListener(this::exportWeeklyTableCsv);
        top.add(new JLabel("Rolling 7-Day Performance Summary"));
        top.add(refreshBtn);
        top.add(exportCsvBtn);
        top.add(exportPdfBtn);
        top.add(exportTableCsvBtn);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 3, 10, 10));
        weeklyRevLabel = createKPICard(kpiGrid, "7-Day Total Revenue", "₹0.00", new Color(40, 167, 69));
        weeklyCountLabel = createKPICard(kpiGrid, "7-Day Orders", "0", new Color(0, 123, 255));
        weeklyTopLabel = createKPICard(kpiGrid, "7-Day Top Item", "None", new Color(111, 66, 193));

        JPanel north = new JPanel(new BorderLayout());
        north.add(top, BorderLayout.NORTH);
        north.add(kpiGrid, BorderLayout.SOUTH);
        panel.add(north, BorderLayout.NORTH);

        String[] cols = {"Date", "Day of Week", "Daily Gross Revenue (₹)"};
        weeklyTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        weeklyTable = new JTable(weeklyTableModel);
        weeklyTable.setRowHeight(26);
        panel.add(new JScrollPane(weeklyTable), BorderLayout.CENTER);

        return panel;
    }

    // 3. Monthly Panel
    private JPanel createMonthlyPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        JButton refreshBtn = new JButton("Refresh Month");
        refreshBtn.addActionListener(e -> refreshMonthlyReport());
        JButton exportCsvBtn = new JButton("Export CSV");
        exportCsvBtn.addActionListener(this::exportMonthlyCsv);
        JButton exportPdfBtn = new JButton("Export PDF");
        exportPdfBtn.addActionListener(this::exportMonthlyPdf);
        JButton exportTableCsvBtn = new JButton("Export Table CSV");
        exportTableCsvBtn.addActionListener(this::exportMonthlyTableCsv);
        top.add(new JLabel("Monthly Sales Velocity (" + YearMonth.now() + ")"));
        top.add(refreshBtn);
        top.add(exportCsvBtn);
        top.add(exportPdfBtn);
        top.add(exportTableCsvBtn);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 2, 10, 10));
        monthlyRevLabel = createKPICard(kpiGrid, "Month-To-Date Revenue", "₹0.00", new Color(40, 167, 69));
        monthlyCountLabel = createKPICard(kpiGrid, "Total Month Invoices", "0", new Color(0, 123, 255));

        JPanel north = new JPanel(new BorderLayout());
        north.add(top, BorderLayout.NORTH);
        north.add(kpiGrid, BorderLayout.SOUTH);
        panel.add(north, BorderLayout.NORTH);

        // Split view: Top Movers on left, Payment Distribution on right
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0.5);

        // Top movers
        String[] topCols = {"Product ID", "Quantity Sold"};
        monthlyTopMoversModel = new DefaultTableModel(topCols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        monthlyTopMoversTable = new JTable(monthlyTopMoversModel);
        monthlyTopMoversTable.setRowHeight(24);
        JPanel p1 = new JPanel(new BorderLayout());
        p1.setBorder(BorderFactory.createTitledBorder("Top 5 Fast-Moving Items"));
        p1.add(new JScrollPane(monthlyTopMoversTable));
        split.setLeftComponent(p1);

        // Tender Distribution
        String[] payCols = {"Payment Tender Mode", "Revenue Settled (₹)"};
        monthlyPaymentModel = new DefaultTableModel(payCols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        monthlyPaymentTable = new JTable(monthlyPaymentModel);
        monthlyPaymentTable.setRowHeight(24);
        JPanel p2 = new JPanel(new BorderLayout());
        p2.setBorder(BorderFactory.createTitledBorder("Revenue by Tender Channel"));
        p2.add(new JScrollPane(monthlyPaymentTable));
        split.setRightComponent(p2);

        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    private JLabel createKPICard(JPanel parent, String title, String initialValue, Color color) {
        JPanel card = new JPanel(new BorderLayout(4, 4));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 220, 220)),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        card.setBackground(Color.WHITE);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        titleLbl.setForeground(new Color(100, 100, 100));

        JLabel valLbl = new JLabel(initialValue);
        valLbl.setFont(new Font("Segoe UI", Font.BOLD, 17));
        valLbl.setForeground(color);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valLbl, BorderLayout.CENTER);
        parent.add(card);
        return valLbl;
    }

    public void refreshAllReports() {
        refreshDailyReport();
        refreshWeeklyReport();
        refreshMonthlyReport();
    }

    public void refreshDailyReport() {
        new SwingWorker<ReportService.DailySummary, Void>() {
            @Override
            protected ReportService.DailySummary doInBackground() {
                return reportService.getDailySummary(LocalDate.now());
            }

            @Override
            protected void done() {
                try {
                    ReportService.DailySummary daily = get();
                    dailyRevLabel.setText(String.format("₹%.2f", daily.totalRevenue));
                    dailyTaxLabel.setText(String.format("₹%.2f", daily.totalTax));
                    dailyDiscLabel.setText(String.format("₹%.2f", daily.totalDiscounts));
                    dailyCountLabel.setText(String.valueOf(daily.transactionCount));
                    dailyTopLabel.setText(daily.topSellingItem);

                    dailyTableModel.setRowCount(0);
                    for (SalesRecord r : daily.records) {
                        dailyTableModel.addRow(new Object[]{
                                r.getBillId(),
                                DateHelper.formatDisplay(r.getTimestamp()),
                                r.getCashierUsername(),
                                r.getItemSummary(),
                                String.format("%.2f", r.getSubtotal()),
                                String.format("%.2f", r.getTax()),
                                String.format("%.2f", r.getDiscount()),
                                String.format("%.2f", r.getGrandTotal()),
                                r.getPaymentMode(),
                                r.getTransactionId()
                        });
                    }
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    public void refreshWeeklyReport() {
        new SwingWorker<ReportService.WeeklySummary, Void>() {
            @Override
            protected ReportService.WeeklySummary doInBackground() {
                return reportService.getWeeklySummary(LocalDate.now());
            }

            @Override
            protected void done() {
                try {
                    ReportService.WeeklySummary weekly = get();
                    weeklyRevLabel.setText(String.format("₹%.2f", weekly.totalRevenue));
                    weeklyCountLabel.setText(String.valueOf(weekly.totalTransactions));
                    weeklyTopLabel.setText(weekly.topSellingItem);

                    weeklyTableModel.setRowCount(0);
                    for (Map.Entry<LocalDate, Double> entry : weekly.dailyRevenueTrend.entrySet()) {
                        weeklyTableModel.addRow(new Object[]{
                                DateHelper.formatDate(entry.getKey()),
                                entry.getKey().getDayOfWeek().name(),
                                String.format("%.2f", entry.getValue())
                        });
                    }
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    public void refreshMonthlyReport() {
        new SwingWorker<ReportService.MonthlySummary, Void>() {
            @Override
            protected ReportService.MonthlySummary doInBackground() {
                return reportService.getMonthlySummary(YearMonth.now());
            }

            @Override
            protected void done() {
                try {
                    ReportService.MonthlySummary monthly = get();
                    monthlyRevLabel.setText(String.format("₹%.2f", monthly.totalRevenue));
                    monthlyCountLabel.setText(String.valueOf(monthly.totalTransactions));

                    monthlyTopMoversModel.setRowCount(0);
                    for (Map.Entry<String, Integer> e : monthly.topItems) {
                        monthlyTopMoversModel.addRow(new Object[]{e.getKey(), e.getValue()});
                    }

                    monthlyPaymentModel.setRowCount(0);
                    for (Map.Entry<String, Double> e : monthly.paymentMethodTotals.entrySet()) {
                        monthlyPaymentModel.addRow(new Object[]{e.getKey(), String.format("%.2f", e.getValue())});
                    }
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    // ==================== StockAlertListener Implementation ====================

    @Override
    public void onStockDepleted(StockAlertEvent event) {
        showAlertToast(event.getMessage(), StockAlertEvent.AlertType.OUT_OF_STOCK);
    }

    @Override
    public void onStockLow(StockAlertEvent event) {
        showAlertToast(event.getMessage(), StockAlertEvent.AlertType.LOW_STOCK);
    }

    @Override
    public void onRestocked(StockAlertEvent event) {
        showAlertToast(event.getMessage(), StockAlertEvent.AlertType.RESTOCKED);
    }

    private void showAlertToast(String message, StockAlertEvent.AlertType type) {
        if (toastTimer != null) {
            toastTimer.cancel();
        }
        if (alertToast != null) {
            alertToast.dispose();
        }

        alertToast = new JWindow(SwingUtilities.getWindowAncestor(this));
        JPanel toastPanel = new JPanel(new BorderLayout(8, 8));
        toastPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(getToastBorderColor(type), 2),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)));
        toastPanel.setBackground(getToastBgColor(type));

        JLabel iconLabel = new JLabel(getToastIcon(type));
        iconLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        iconLabel.setForeground(getToastFgColor(type));

        JLabel msgLabel = new JLabel("<html><div style='width: 300px;'>" + message + "</div></html>");
        msgLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        msgLabel.setForeground(getToastFgColor(type));

        toastPanel.add(iconLabel, BorderLayout.WEST);
        toastPanel.add(msgLabel, BorderLayout.CENTER);

        alertToast.setContentPane(toastPanel);
        alertToast.pack();

        Point pos = this.getLocationOnScreen();
        Dimension parentSize = this.getSize();
        Dimension toastSize = alertToast.getSize();
        alertToast.setLocation(pos.x + parentSize.width - toastSize.width - 20, pos.y + 80);

        alertToast.setVisible(true);

        toastTimer = new Timer();
        toastTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                SwingUtilities.invokeLater(() -> {
                    if (alertToast != null) {
                        alertToast.dispose();
                        alertToast = null;
                    }
                });
            }
        }, 4000);
    }

    private Color getToastBorderColor(StockAlertEvent.AlertType type) {
        switch (type) {
            case OUT_OF_STOCK: return new Color(200, 40, 40);
            case LOW_STOCK: return new Color(200, 120, 0);
            case RESTOCKED: return new Color(30, 130, 60);
            default: return Color.GRAY;
        }
    }

    private Color getToastBgColor(StockAlertEvent.AlertType type) {
        switch (type) {
            case OUT_OF_STOCK: return new Color(255, 235, 235);
            case LOW_STOCK: return new Color(255, 243, 224);
            case RESTOCKED: return new Color(232, 245, 233);
            default: return Color.WHITE;
        }
    }

    private Color getToastFgColor(StockAlertEvent.AlertType type) {
        switch (type) {
            case OUT_OF_STOCK: return new Color(180, 0, 0);
            case LOW_STOCK: return new Color(180, 100, 0);
            case RESTOCKED: return new Color(20, 100, 40);
            default: return Color.BLACK;
        }
    }

    private String getToastIcon(StockAlertEvent.AlertType type) {
        switch (type) {
            case OUT_OF_STOCK: return "⬤ OUT OF STOCK";
            case LOW_STOCK: return "⚠ LOW STOCK";
            case RESTOCKED: return "✓ RESTOCKED";
            default: return "ℹ";
        }
    }

    // ==================== Export Handlers ====================

    private void exportDailyCsv(ActionEvent e) {
        new SwingWorker<File, Void>() {
            @Override
            protected File doInBackground() throws Exception {
                ReportService.DailySummary summary = reportService.getDailySummary(LocalDate.now());
                return exportService.exportDailyToCsv(summary, null);
            }
            @Override
            protected void done() {
                try {
                    File file = get();
                    showExportSuccess(file);
                } catch (Exception ex) {
                    showExportError(ex);
                }
            }
        }.execute();
    }

    private void exportDailyPdf(ActionEvent e) {
        new SwingWorker<File, Void>() {
            @Override
            protected File doInBackground() throws Exception {
                ReportService.DailySummary summary = reportService.getDailySummary(LocalDate.now());
                return exportService.exportDailyToPdf(summary, null);
            }
            @Override
            protected void done() {
                try {
                    File file = get();
                    showExportSuccess(file);
                } catch (Exception ex) {
                    showExportError(ex);
                }
            }
        }.execute();
    }

    private void exportDailyTableCsv(ActionEvent e) {
        if (dailyTable == null || dailyTable.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No data in table to export.", "Export", JOptionPane.WARNING_MESSAGE);
            return;
        }
        new SwingWorker<File, Void>() {
            @Override
            protected File doInBackground() throws Exception {
                String filename = "Daily_Transactions_" + LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".csv";
                return exportService.exportTableToCsv(dailyTable, filename, null);
            }
            @Override
            protected void done() {
                try {
                    File file = get();
                    showExportSuccess(file);
                } catch (Exception ex) {
                    showExportError(ex);
                }
            }
        }.execute();
    }

    private void exportWeeklyCsv(ActionEvent e) {
        new SwingWorker<File, Void>() {
            @Override
            protected File doInBackground() throws Exception {
                ReportService.WeeklySummary summary = reportService.getWeeklySummary(LocalDate.now());
                return exportService.exportWeeklyToCsv(summary, null);
            }
            @Override
            protected void done() {
                try {
                    File file = get();
                    showExportSuccess(file);
                } catch (Exception ex) {
                    showExportError(ex);
                }
            }
        }.execute();
    }

    private void exportWeeklyPdf(ActionEvent e) {
        new SwingWorker<File, Void>() {
            @Override
            protected File doInBackground() throws Exception {
                ReportService.WeeklySummary summary = reportService.getWeeklySummary(LocalDate.now());
                return exportService.exportWeeklyToPdf(summary, null);
            }
            @Override
            protected void done() {
                try {
                    File file = get();
                    showExportSuccess(file);
                } catch (Exception ex) {
                    showExportError(ex);
                }
            }
        }.execute();
    }

    private void exportWeeklyTableCsv(ActionEvent e) {
        if (weeklyTable == null || weeklyTable.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No data in table to export.", "Export", JOptionPane.WARNING_MESSAGE);
            return;
        }
        new SwingWorker<File, Void>() {
            @Override
            protected File doInBackground() throws Exception {
                String filename = "Weekly_Trend_" + LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".csv";
                return exportService.exportTableToCsv(weeklyTable, filename, null);
            }
            @Override
            protected void done() {
                try {
                    File file = get();
                    showExportSuccess(file);
                } catch (Exception ex) {
                    showExportError(ex);
                }
            }
        }.execute();
    }

    private void exportMonthlyCsv(ActionEvent e) {
        new SwingWorker<File, Void>() {
            @Override
            protected File doInBackground() throws Exception {
                ReportService.MonthlySummary summary = reportService.getMonthlySummary(YearMonth.now());
                return exportService.exportMonthlyToCsv(summary, null);
            }
            @Override
            protected void done() {
                try {
                    File file = get();
                    showExportSuccess(file);
                } catch (Exception ex) {
                    showExportError(ex);
                }
            }
        }.execute();
    }

    private void exportMonthlyPdf(ActionEvent e) {
        new SwingWorker<File, Void>() {
            @Override
            protected File doInBackground() throws Exception {
                ReportService.MonthlySummary summary = reportService.getMonthlySummary(YearMonth.now());
                return exportService.exportMonthlyToPdf(summary, null);
            }
            @Override
            protected void done() {
                try {
                    File file = get();
                    showExportSuccess(file);
                } catch (Exception ex) {
                    showExportError(ex);
                }
            }
        }.execute();
    }

    private void exportMonthlyTableCsv(ActionEvent e) {
        JTable sourceTable = (monthlyTopMoversTable != null && monthlyTopMoversTable.getRowCount() > 0) ? monthlyTopMoversTable : monthlyPaymentTable;
        if (sourceTable == null || sourceTable.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No data in table to export.", "Export", JOptionPane.WARNING_MESSAGE);
            return;
        }
        new SwingWorker<File, Void>() {
            @Override
            protected File doInBackground() throws Exception {
                String filename = "Monthly_" + (sourceTable == monthlyTopMoversTable ? "TopMovers" : "PaymentDist") + "_" + YearMonth.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM")) + ".csv";
                return exportService.exportTableToCsv(sourceTable, filename, null);
            }
            @Override
            protected void done() {
                try {
                    File file = get();
                    showExportSuccess(file);
                } catch (Exception ex) {
                    showExportError(ex);
                }
            }
        }.execute();
    }

    private void showExportSuccess(File file) {
        JOptionPane.showMessageDialog(this,
                "Report exported successfully!\n\nSaved to: " + file.getAbsolutePath(),
                "Export Complete", JOptionPane.INFORMATION_MESSAGE);
        ExportService.openContainingFolder(file);
    }

    private void showExportError(Exception ex) {
        String msg = ex.getMessage();
        if (msg != null && msg.contains("PDF print service")) {
            msg = "PDF export requires a PDF printer (e.g., 'Microsoft Print to PDF').\n" +
                  "Please install one or use CSV export instead.\n\n" +
                  "Details: " + msg;
        }
        JOptionPane.showMessageDialog(this,
                "Export failed: " + msg,
                "Export Error", JOptionPane.ERROR_MESSAGE);
    }
}
