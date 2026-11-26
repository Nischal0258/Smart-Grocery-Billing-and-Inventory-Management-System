package com.grocery.ui;

import com.grocery.model.*;
import com.grocery.service.AuthService;
import com.grocery.service.InventoryService;
import com.grocery.service.StockAlertEvent;
import com.grocery.service.StockAlertListener;
import com.grocery.util.DateHelper;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Inventory Management Screen providing real-time stock auditing,
 * low-inventory highlighting, restock triggers, and product additions.
 */
public class InventoryPanel extends JPanel implements StockAlertListener {
    private final InventoryService inventoryService;
    private final AuthService authService;
    private final Runnable onDataUpdated;

    private DefaultTableModel tableModel;
    private JTable inventoryTable;
    private JTextField searchField;
    private JComboBox<String> filterCombo;

    // Non-blocking alert toast
    private JWindow alertToast;
    private Timer toastTimer;

    public InventoryPanel(InventoryService inventoryService, AuthService authService, Runnable onDataUpdated) {
        this.inventoryService = inventoryService;
        this.authService = authService;
        this.onDataUpdated = onDataUpdated;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        initUI();
        refreshTable();

        // Register for stock alerts
        inventoryService.addStockAlertListener(this);
    }

    private void initUI() {
        // Top Filter & Search Bar
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));

        searchField = new JTextField(15);
        searchField.addActionListener(e -> refreshTable());
        JButton searchBtn = new JButton("Search");
        searchBtn.addActionListener(e -> refreshTable());

        filterCombo = new JComboBox<>(new String[]{"All Products", "Low Stock Alerts Only", "Perishables Near Expiry"});
        filterCombo.addActionListener(e -> refreshTable());

        topBar.add(new JLabel("Filter:"));
        topBar.add(filterCombo);
        topBar.add(new JLabel("Search:"));
        topBar.add(searchField);
        topBar.add(searchBtn);

        add(topBar, BorderLayout.NORTH);

        // Inventory Table
        String[] columns = {"ID", "Name", "Category", "Base Price (₹)", "Stock", "Threshold", "Tax Rate", "Status & Attributes"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        inventoryTable = new JTable(tableModel);
        inventoryTable.setRowHeight(26);
        inventoryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Custom Cell Renderer to highlight Low Stock in warm red/orange
        inventoryTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected) {
                    try {
                        int stock = Integer.parseInt(table.getValueAt(row, 4).toString());
                        int threshold = Integer.parseInt(table.getValueAt(row, 5).toString());
                        if (stock <= threshold) {
                            c.setBackground(new Color(255, 235, 235)); // Soft red highlight
                            c.setForeground(new Color(180, 0, 0));
                        } else {
                            c.setBackground(Color.WHITE);
                            c.setForeground(Color.BLACK);
                        }
                    } catch (Exception ignored) {
                        c.setBackground(Color.WHITE);
                        c.setForeground(Color.BLACK);
                    }
                }
                return c;
            }
        });

        add(new JScrollPane(inventoryTable), BorderLayout.CENTER);

        // Bottom Action Bar
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));

        JButton restockBtn = new JButton("Restock / Add Quantity");
        restockBtn.addActionListener(e -> handleRestock());

        JButton addProductBtn = new JButton("Add New Product");
        addProductBtn.setBackground(new Color(40, 167, 69));
        addProductBtn.setForeground(Color.BLACK);
        addProductBtn.addActionListener(e -> handleAddProduct());

        JButton deleteProductBtn = new JButton("Delete Product");
        deleteProductBtn.setBackground(new Color(220, 53, 69));
        deleteProductBtn.setForeground(Color.BLACK);
        deleteProductBtn.addActionListener(e -> handleDeleteProduct());

        bottomBar.add(restockBtn);
        bottomBar.add(addProductBtn);
        bottomBar.add(deleteProductBtn);

        add(bottomBar, BorderLayout.SOUTH);
    }

    public void refreshTable() {
        tableModel.setRowCount(0);
        String filter = (String) filterCombo.getSelectedItem();
        String query = searchField.getText().trim();

        List<Product> list;
        if ("Low Stock Alerts Only".equals(filter)) {
            list = inventoryService.getLowStockProducts();
        } else if ("Perishables Near Expiry".equals(filter)) {
            list = new java.util.ArrayList<>(inventoryService.getNearExpiryProducts(7));
        } else {
            list = inventoryService.searchProducts(query);
        }

        for (Product p : list) {
            String status = p.getSpecificAttributes();
            if (p.isLowStock()) {
                status += " [LOW STOCK!]";
            }

            tableModel.addRow(new Object[]{
                    p.getId(),
                    p.getName(),
                    p.getCategoryName(),
                    String.format("%.2f", p.getBasePrice()),
                    p.getStockQuantity(),
                    p.getLowStockThreshold(),
                    String.format("%.0f%%", p.getTaxRate() * 100),
                    status
            });
        }
    }

    private void handleRestock() {
        int row = inventoryTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a product to restock.", "Notice", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String id = (String) tableModel.getValueAt(row, 0);
        String name = (String) tableModel.getValueAt(row, 1);
        String input = JOptionPane.showInputDialog(this,
                "Enter quantity to add to stock for [" + name + "]:",
                "Restock Product", JOptionPane.QUESTION_MESSAGE);

        if (input != null && !input.trim().isEmpty()) {
            try {
                int qty = Integer.parseInt(input.trim());
                if (qty <= 0) throw new NumberFormatException();
                inventoryService.restock(id, qty);
                JOptionPane.showMessageDialog(this, "Stock updated successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                refreshTable();
                if (onDataUpdated != null) onDataUpdated.run();
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Please enter a valid positive integer.", "Invalid Input", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void handleAddProduct() {
        if (!authService.isManagerLoggedIn()) {
            JOptionPane.showMessageDialog(this, "Access Denied: Only Store Managers can add products.",
                    "Permission Denied", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Add Product Dialog
        JDialog dlg = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Add New Product", true);
        dlg.setSize(440, 480);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new GridLayout(8, 2, 8, 8));

        JTextField idField = new JTextField("P" + (System.currentTimeMillis() % 1000));
        JTextField nameField = new JTextField();
        JComboBox<String> categoryCombo = new JComboBox<>(new String[]{
                "PERISHABLE", "PACKAGED", "BEVERAGE", "HOUSEHOLD", "PERSONAL_CARE", "WEIGHED_PRODUCE"
        });
        JTextField priceField = new JTextField("50.00");
        JTextField stockField = new JTextField("25");
        JTextField thresholdField = new JTextField("5");
        JTextField extraField = new JTextField(); // Expiry date or weight or brand
        JLabel extraLabel = new JLabel("Expiry Date (YYYY-MM-DD):");

        categoryCombo.addActionListener(e -> {
            String cat = (String) categoryCombo.getSelectedItem();
            switch (cat) {
                case "PERISHABLE":
                    extraLabel.setText("Expiry Date (YYYY-MM-DD):");
                    extraField.setText(DateHelper.formatDate(LocalDate.now().plusDays(7)));
                    break;
                case "PACKAGED":
                    extraLabel.setText("Net Weight (grams):");
                    extraField.setText("500");
                    break;
                case "BEVERAGE":
                    extraLabel.setText("Volume (ml):");
                    extraField.setText("750");
                    break;
                case "HOUSEHOLD":
                    extraLabel.setText("Hazardous (true/false):");
                    extraField.setText("false");
                    break;
                case "PERSONAL_CARE":
                    extraLabel.setText("Brand Name:");
                    extraField.setText("Brand");
                    break;
                case "WEIGHED_PRODUCE":
                    extraLabel.setText("Tare Wt (kg); Organic (true/false):");
                    extraField.setText("0.05;false");
                    break;
            }
        });
        categoryCombo.setSelectedIndex(0);

        dlg.add(new JLabel("Product ID:")); dlg.add(idField);
        dlg.add(new JLabel("Name:")); dlg.add(nameField);
        dlg.add(new JLabel("Category:")); dlg.add(categoryCombo);
        dlg.add(new JLabel("Base Price (₹):")); dlg.add(priceField);
        dlg.add(new JLabel("Initial Stock:")); dlg.add(stockField);
        dlg.add(new JLabel("Low Stock Threshold:")); dlg.add(thresholdField);
        dlg.add(extraLabel); dlg.add(extraField);

        JButton saveBtn = new JButton("Save Product");
        saveBtn.addActionListener(e -> {
            try {
                String id = idField.getText().trim();
                String name = nameField.getText().trim();
                if (name.isEmpty()) throw new IllegalArgumentException("Product name cannot be empty");
                double price = Double.parseDouble(priceField.getText().trim());
                int stock = Integer.parseInt(stockField.getText().trim());
                int threshold = Integer.parseInt(thresholdField.getText().trim());
                String cat = (String) categoryCombo.getSelectedItem();

                Product p;
                if ("PERISHABLE".equals(cat)) {
                    LocalDate exp = DateHelper.parseDate(extraField.getText());
                    p = new PerishableProduct(id, name, price, stock, threshold, exp);
                } else if ("PACKAGED".equals(cat)) {
                    double wt = Double.parseDouble(extraField.getText().trim());
                    p = new PackagedFoodProduct(id, name, price, stock, threshold, wt);
                } else if ("BEVERAGE".equals(cat)) {
                    double vol = Double.parseDouble(extraField.getText().trim());
                    p = new BeverageProduct(id, name, price, stock, threshold, vol, false);
                } else if ("HOUSEHOLD".equals(cat)) {
                    boolean haz = Boolean.parseBoolean(extraField.getText().trim());
                    p = new HouseholdProduct(id, name, price, stock, threshold, haz);
                } else if ("WEIGHED_PRODUCE".equals(cat)) {
                    String[] parts = extraField.getText().trim().split(";");
                    double tare = parts.length > 0 ? Double.parseDouble(parts[0].trim()) : 0.05;
                    boolean org = parts.length > 1 && Boolean.parseBoolean(parts[1].trim());
                    p = new WeighedProduceProduct(id, name, price, stock, threshold, tare, org, "Local Farm");
                } else {
                    p = new PersonalCareProduct(id, name, price, stock, threshold, extraField.getText().trim());
                }

                boolean added = inventoryService.addProduct(p);
                if (added) {
                    JOptionPane.showMessageDialog(dlg, "Product added successfully!");
                    dlg.dispose();
                    refreshTable();
                    if (onDataUpdated != null) onDataUpdated.run();
                } else {
                    JOptionPane.showMessageDialog(dlg, "Failed to add. Duplicate product ID?", "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dlg, "Invalid input: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JButton cancelBtn = new JButton("Cancel");
        cancelBtn.addActionListener(e -> dlg.dispose());

        dlg.add(saveBtn);
        dlg.add(cancelBtn);
        dlg.setVisible(true);
    }

    private void handleDeleteProduct() {
        if (!authService.isManagerLoggedIn()) {
            JOptionPane.showMessageDialog(this, "Access Denied: Only Store Managers can delete products.",
                    "Permission Denied", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int row = inventoryTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a product to delete.", "Notice", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String id = (String) tableModel.getValueAt(row, 0);
        String name = (String) tableModel.getValueAt(row, 1);

        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to delete [" + id + " - " + name + "] permanently?",
                "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            boolean deleted = inventoryService.deleteProduct(id);
            if (deleted) {
                JOptionPane.showMessageDialog(this, "Product deleted.");
                refreshTable();
                if (onDataUpdated != null) onDataUpdated.run();
            } else {
                JOptionPane.showMessageDialog(this, "Could not delete product.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // ==================== StockAlertListener Implementation ====================

    @Override
    public void onStockDepleted(StockAlertEvent event) {
        showAlertToast(event.getMessage(), StockAlertEvent.AlertType.OUT_OF_STOCK);
        refreshTable(); // Auto-refresh to show updated stock
        scrollToProduct(event.getProduct().getId());
    }

    @Override
    public void onStockLow(StockAlertEvent event) {
        showAlertToast(event.getMessage(), StockAlertEvent.AlertType.LOW_STOCK);
        refreshTable();
        scrollToProduct(event.getProduct().getId());
    }

    @Override
    public void onRestocked(StockAlertEvent event) {
        showAlertToast(event.getMessage(), StockAlertEvent.AlertType.RESTOCKED);
        refreshTable();
        scrollToProduct(event.getProduct().getId());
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

    private void scrollToProduct(String productId) {
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            if (productId.equals(tableModel.getValueAt(i, 0))) {
                inventoryTable.setRowSelectionInterval(i, i);
                inventoryTable.scrollRectToVisible(inventoryTable.getCellRect(i, 0, true));
                break;
            }
        }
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
}
