package com.grocery;

import com.grocery.dao.ProductDAO;
import com.grocery.dao.SalesDAO;
import com.grocery.dao.UserDAO;
import com.grocery.service.*;
import com.grocery.ui.LoginFrame;

import javax.swing.*;
import java.io.File;

/**
 * Application Entry Point for the Smart Grocery Billing and Inventory Management System.
 * Developed for II B.Tech I Sem CSE PBL, Geethanjali College of Engineering and Technology.
 */
public class Main {
    public static void main(String[] args) {
        // Ensure directories exist
        new File("data").mkdirs();
        new File("receipts").mkdirs();

        // Configure Modern FlatLaf Look & Feel (matching PPT Slide 6 & 9)
        try {
            com.formdev.flatlaf.FlatLightLaf.setup();
            UIManager.put("Button.arc", 12);
            UIManager.put("Component.arc", 10);
            UIManager.put("TextComponent.arc", 10);
            UIManager.put("Table.rowHeight", 26);
            UIManager.put("TabbedPane.selectedBackground", new java.awt.Color(230, 240, 255));
        } catch (Throwable t) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
        }

        SwingUtilities.invokeLater(() -> {
            try {
                // Initialize Data Access Objects (CSV File Repositories)
                UserDAO userDAO = new UserDAO("data/users.csv");
                ProductDAO productDAO = new ProductDAO("data/products.csv");
                SalesDAO salesDAO = new SalesDAO("data/sales_log.csv");

                // Initialize Domain Services
                AlertService alertService = new AlertService();
                InventoryService inventoryService = new InventoryService(productDAO, alertService);
                BillingService billingService = new BillingService(inventoryService, salesDAO);
                AuthService authService = new AuthService(userDAO);
                ReportService reportService = new ReportService(salesDAO);

                // Launch Authentication Window
                LoginFrame loginFrame = new LoginFrame(authService, inventoryService, billingService, reportService);
                loginFrame.setVisible(true);

            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null,
                        "Fatal initialization error: " + e.getMessage(),
                        "System Startup Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
