package com.grocery.ui;

import com.grocery.model.User;
import com.grocery.service.AuthService;
import com.grocery.service.BillingService;
import com.grocery.service.InventoryService;
import com.grocery.service.ReportService;
import com.grocery.service.StockAlertEvent;
import com.grocery.service.StockAlertListener;

import javax.swing.*;
import java.awt.*;

/**
 * Main application desktop shell containing navigation tabs,
 * role-based security visibility, and unified data refresh callbacks.
 */
public class MainDashboardFrame extends JFrame implements StockAlertListener {
    private final AuthService authService;
    private final InventoryService inventoryService;
    private final BillingService billingService;
    private final ReportService reportService;

    private POSPanel posPanel;
    private InventoryPanel inventoryPanel;
    private ReportsPanel reportsPanel;
    private UserManagementPanel userPanel;
    private JTabbedPane tabbedPane;

    public MainDashboardFrame(AuthService authService,
                              InventoryService inventoryService,
                              BillingService billingService,
                              ReportService reportService) {
        this.authService = authService;
        this.inventoryService = inventoryService;
        this.billingService = billingService;
        this.reportService = reportService;

        setTitle("Smart Grocery Billing and Inventory Management System - GCET PBL");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 780);
        setMinimumSize(new Dimension(960, 640));
        setLocationRelativeTo(null);

        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout());

        // Header Panel
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(24, 43, 73));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JPanel titleBlock = new JPanel(new GridLayout(2, 1));
        titleBlock.setOpaque(false);

        JLabel titleLabel = new JLabel("SMART GROCERY BILLING & INVENTORY MANAGEMENT SYSTEM");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 17));
        titleLabel.setForeground(Color.WHITE);

        JLabel subLabel = new JLabel("GCET CSE | II B.Tech I Sem PBL | T. Nischal (25R11A05C4)");
        subLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subLabel.setForeground(new Color(180, 205, 235));

        titleBlock.add(titleLabel);
        titleBlock.add(subLabel);
        headerPanel.add(titleBlock, BorderLayout.WEST);

        // User info & Logout
        JPanel userBlock = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        userBlock.setOpaque(false);

        User current = authService.getCurrentUser();
        String roleStr = current != null ? current.getRole().name() : "GUEST";
        String nameStr = current != null ? current.getFullName() : "User";

        JLabel userBadge = new JLabel("Logged in: " + nameStr + " [" + roleStr + "]");
        userBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        userBadge.setForeground(Color.WHITE);

        JButton simBtn = new JButton("Concurrency Simulator");
        simBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        simBtn.setBackground(new Color(245, 166, 35));
        simBtn.setForeground(Color.BLACK);
        simBtn.setFocusPainted(false);
        simBtn.setToolTipText("Open Pessimistic Row-Level Lock & Concurrency Timeline Simulator");
        simBtn.addActionListener(e -> {
            ConcurrencySimulatorDialog dlg = new ConcurrencySimulatorDialog(this, inventoryService);
            dlg.setVisible(true);
        });

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setBackground(new Color(220, 53, 69));
        logoutBtn.setForeground(Color.BLACK);
        logoutBtn.setFocusPainted(false);
        logoutBtn.addActionListener(e -> handleLogout());

        userBlock.add(userBadge);
        userBlock.add(simBtn);
        userBlock.add(logoutBtn);
        headerPanel.add(userBlock, BorderLayout.EAST);

        add(headerPanel, BorderLayout.NORTH);

        // Tabbed Pane
        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        Runnable refreshCallback = this::refreshAllViews;

        posPanel = new POSPanel(inventoryService, billingService, refreshCallback);
        inventoryPanel = new InventoryPanel(inventoryService, authService, refreshCallback);
        reportsPanel = new ReportsPanel(reportService);

        tabbedPane.addTab("POS Billing Counter", posPanel);
        tabbedPane.addTab("Inventory & Stock Control", inventoryPanel);
        tabbedPane.addTab("Sales Auditing & Reports", reportsPanel);

        // Role-based security for User Management Tab
        if (authService.isManagerLoggedIn()) {
            userPanel = new UserManagementPanel(authService);
            tabbedPane.addTab("Staff & Account Management", userPanel);
        }

        add(tabbedPane, BorderLayout.CENTER);

        // Register this frame as a stock alert listener to route to all panels
        inventoryService.addStockAlertListener(this);
    }

    private void refreshAllViews() {
        if (posPanel != null) posPanel.refreshCatalog();
        if (inventoryPanel != null) inventoryPanel.refreshTable();
        if (reportsPanel != null) reportsPanel.refreshAllReports();
    }

    private void handleLogout() {
        int opt = JOptionPane.showConfirmDialog(this, "Are you sure you want to log out?",
                "Confirm Logout", JOptionPane.YES_NO_OPTION);
        if (opt == JOptionPane.YES_OPTION) {
            authService.logout();
            dispose();
            SwingUtilities.invokeLater(() -> {
                LoginFrame login = new LoginFrame(authService, inventoryService, billingService, reportService);
                login.setVisible(true);
            });
        }
    }

    // ==================== StockAlertListener Implementation ====================

    @Override
    public void onStockDepleted(StockAlertEvent event) {
        // Route to all panels that implement StockAlertListener
        if (posPanel != null) posPanel.onStockDepleted(event);
        if (inventoryPanel != null) inventoryPanel.onStockDepleted(event);
        if (reportsPanel != null) reportsPanel.onStockDepleted(event);
    }

    @Override
    public void onStockLow(StockAlertEvent event) {
        if (posPanel != null) posPanel.onStockLow(event);
        if (inventoryPanel != null) inventoryPanel.onStockLow(event);
        if (reportsPanel != null) reportsPanel.onStockLow(event);
    }

    @Override
    public void onRestocked(StockAlertEvent event) {
        if (posPanel != null) posPanel.onRestocked(event);
        if (inventoryPanel != null) inventoryPanel.onRestocked(event);
        if (reportsPanel != null) reportsPanel.onRestocked(event);
    }
}
