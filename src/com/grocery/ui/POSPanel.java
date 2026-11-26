package com.grocery.ui;

import com.grocery.discount.*;
import com.grocery.hardware.BarcodeScannerHandler;
import com.grocery.model.*;
import com.grocery.payment.*;
import com.grocery.service.AlertService;
import com.grocery.service.BillingService;
import com.grocery.service.InventoryService;
import com.grocery.service.StockAlertEvent;
import com.grocery.service.StockAlertListener;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.File;
import java.util.List;
import java.util.Optional;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Point of Sale (POS) checkout interface for grocery cashiers.
 */
public class POSPanel extends JPanel implements StockAlertListener {
    private final InventoryService inventoryService;
    private final BillingService billingService;
    private final Runnable onDataUpdated;

    // Barcode Scanner
    private JLabel scannerStatusLabel;

    // Catalog Table
    private DefaultTableModel catalogModel;
    private JTable catalogTable;
    private JTextField searchField;
    private JSpinner qtySpinner;
    private JComboBox<DiscountPolicy> discountCombo;

    // Cart Table
    private DefaultTableModel cartModel;
    private JTable cartTable;
    private JLabel subtotalLabel;
    private JLabel taxLabel;
    private JLabel discountLabel;
    private JLabel grandTotalLabel;
    private JCheckBox tieredDiscountCheck;

    // Payment Section
    private JComboBox<String> paymentModeCombo;
    private JPanel paymentDetailsPanel;
    private JTextField cashTenderedField;
    private JLabel changeDueLabel;
    private JTextField upiField;
    private JTextField cardField;
    private JComboBox<String> cardTypeCombo;

    // Non-blocking alert toast
    private JWindow alertToast;
    private Timer toastTimer;

    public POSPanel(InventoryService inventoryService, BillingService billingService, Runnable onDataUpdated) {
        this.inventoryService = inventoryService;
        this.billingService = billingService;
        this.onDataUpdated = onDataUpdated;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        initUI();
        refreshCatalog();
        refreshCart();

        // Register for stock alerts
        inventoryService.addStockAlertListener(this);

        // Hardware Barcode Scanner Integration (Slide 8 & 9)
        BarcodeScannerHandler.getInstance().addListener(this::handleBarcodeScanned);
        BarcodeScannerHandler.getInstance().startListening();
    }

    private void initUI() {
        // Split Pane: Left (Catalog & Selection) | Right (Cart & Checkout)
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, createCatalogPanel(), createCartPanel());
        splitPane.setResizeWeight(0.48);
        splitPane.setDividerLocation(520);
        add(splitPane, BorderLayout.CENTER);
    }

    private JPanel createCatalogPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createTitledBorder("Product Catalog"));

        // North Container: Scanner Bar + Search Bar
        JPanel northBox = new JPanel(new BorderLayout(0, 6));

        // Hardware Barcode Scanner Status Bar
        JPanel scannerBar = new JPanel(new BorderLayout(8, 4));
        scannerBar.setBackground(new Color(240, 245, 255));
        scannerBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(205, 220, 245)),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));

        JLabel scannerBadge = new JLabel("Scanner: [UPOS READY]");
        scannerBadge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        scannerBadge.setForeground(new Color(20, 80, 160));

        scannerStatusLabel = new JLabel("Listening for USB laser scan or simulation.");
        scannerStatusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        scannerStatusLabel.setForeground(Color.DARK_GRAY);

        JButton simScanBtn = new JButton("Simulate Scan");
        simScanBtn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        simScanBtn.setBackground(new Color(225, 238, 255));
        simScanBtn.setToolTipText("Simulate physical barcode scanner scan");
        simScanBtn.addActionListener(e -> promptSimulateBarcode());

        scannerBar.add(scannerBadge, BorderLayout.WEST);
        scannerBar.add(scannerStatusLabel, BorderLayout.CENTER);
        scannerBar.add(simScanBtn, BorderLayout.EAST);

        // Top Search Bar
        JPanel searchBar = new JPanel(new BorderLayout(5, 5));
        searchField = new JTextField();
        searchField.putClientProperty("JTextField.placeholderText", "Search by name, ID, or category...");
        searchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                refreshCatalog();
            }
        });
        JButton clearSearchBtn = new JButton("Clear");
        clearSearchBtn.addActionListener(e -> {
            searchField.setText("");
            refreshCatalog();
        });
        searchBar.add(new JLabel("Quick Search:"), BorderLayout.WEST);
        searchBar.add(searchField, BorderLayout.CENTER);
        searchBar.add(clearSearchBtn, BorderLayout.EAST);

        northBox.add(scannerBar, BorderLayout.NORTH);
        northBox.add(searchBar, BorderLayout.SOUTH);
        panel.add(northBox, BorderLayout.NORTH);

        // Catalog Table
        String[] cols = {"ID", "Name", "Category", "Price (₹)", "Stock", "Tax%"};
        catalogModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        catalogTable = new JTable(catalogModel);
        catalogTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        catalogTable.setRowHeight(24);
        panel.add(new JScrollPane(catalogTable), BorderLayout.CENTER);

        // Add to Cart Controls
        JPanel controlPanel = new JPanel(new GridBagLayout());
        controlPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        controlPanel.add(new JLabel("Qty:"), gbc);

        gbc.gridx = 1; gbc.gridy = 0;
        qtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
        controlPanel.add(qtySpinner, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        controlPanel.add(new JLabel("Discount:"), gbc);

        gbc.gridx = 1; gbc.gridy = 1;
        discountCombo = new JComboBox<>(new DiscountPolicy[]{
                new NoDiscount(),
                new BulkDiscount(5, 0.10),
                new SeasonalDiscount("Festive Sale", 0.15),
                new MemberLoyaltyDiscount(0.05),
                new CategoryDiscount("HOUSEHOLD", "Household Supplies", 0.15)
        });
        controlPanel.add(discountCombo, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        JButton addBtn = new JButton("Add Selected Item to Cart");
        addBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        addBtn.setBackground(new Color(0, 123, 255));
        addBtn.setForeground(Color.BLACK);
        addBtn.addActionListener(e -> handleAddToCart());
        controlPanel.add(addBtn, gbc);

        panel.add(controlPanel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createCartPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createTitledBorder("Active Customer Cart"));

        // Cart Table
        String[] cols = {"Item", "Price", "Qty", "Tax", "Disc", "Total"};
        cartModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        cartTable = new JTable(cartModel);
        cartTable.setRowHeight(24);
        panel.add(new JScrollPane(cartTable), BorderLayout.CENTER);

        // Cart Item Controls
        JPanel cartActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
        JButton removeBtn = new JButton("Remove Selected");
        removeBtn.addActionListener(e -> {
            int row = cartTable.getSelectedRow();
            if (row >= 0) {
                billingService.removeItem(row);
                refreshCart();
            }
        });
        JButton clearBtn = new JButton("Clear Entire Cart");
        clearBtn.addActionListener(e -> {
            billingService.clearCart();
            refreshCart();
        });
        tieredDiscountCheck = new JCheckBox("Apply Big Basket Bonanza (₹100 off on ₹1000+)");
        tieredDiscountCheck.addActionListener(e -> {
            if (tieredDiscountCheck.isSelected()) {
                billingService.applyOrderDiscount(new TieredOrderDiscount(1000.0, 100.0));
            } else {
                billingService.getCurrentBill().recalculateTotals();
            }
            updateSummaryLabels();
        });

        cartActions.add(removeBtn);
        cartActions.add(clearBtn);
        cartActions.add(tieredDiscountCheck);

        // Bottom Settlement Section
        JPanel bottomSection = new JPanel(new BorderLayout(10, 10));
        bottomSection.add(cartActions, BorderLayout.NORTH);

        // Totals Card
        JPanel totalsCard = new JPanel(new GridLayout(4, 2, 5, 4));
        totalsCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        totalsCard.setBackground(new Color(248, 249, 250));

        subtotalLabel = new JLabel("₹0.00");
        taxLabel = new JLabel("₹0.00");
        discountLabel = new JLabel("₹0.00");
        grandTotalLabel = new JLabel("₹0.00");
        grandTotalLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        grandTotalLabel.setForeground(new Color(33, 136, 56));

        totalsCard.add(new JLabel("Subtotal:"));
        totalsCard.add(subtotalLabel);
        totalsCard.add(new JLabel("Taxes (GST):"));
        totalsCard.add(taxLabel);
        totalsCard.add(new JLabel("Discounts:"));
        totalsCard.add(discountLabel);
        JLabel gtTitle = new JLabel("GRAND TOTAL:");
        gtTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        totalsCard.add(gtTitle);
        totalsCard.add(grandTotalLabel);

        // Payment Mode & Checkout Panel
        JPanel checkoutPanel = new JPanel(new BorderLayout(5, 5));
        checkoutPanel.setBorder(BorderFactory.createTitledBorder("Payment Settlement"));

        JPanel tenderSelector = new JPanel(new FlowLayout(FlowLayout.LEFT));
        tenderSelector.add(new JLabel("Mode:"));
        paymentModeCombo = new JComboBox<>(new String[]{"CASH", "UPI", "CARD"});
        paymentModeCombo.addActionListener(e -> updatePaymentForm());
        tenderSelector.add(paymentModeCombo);

        paymentDetailsPanel = new JPanel(new CardLayout());

        // Cash Panel
        JPanel cashPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        cashPanel.add(new JLabel("Cash Received: ₹"));
        cashTenderedField = new JTextField("0.00", 8);
        cashPanel.add(cashTenderedField);
        changeDueLabel = new JLabel("Change Due: ₹0.00");
        changeDueLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        cashPanel.add(changeDueLabel);
        cashTenderedField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                calculateChange();
            }
        });

        // UPI Panel
        JPanel upiPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        upiPanel.add(new JLabel("Customer VPA / UPI ID:"));
        upiField = new JTextField("customer@upi", 16);
        upiPanel.add(upiField);

        // Card Panel
        JPanel cardPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        cardPanel.add(new JLabel("Card No:"));
        cardField = new JTextField("4111222233334444", 14);
        cardPanel.add(cardField);
        cardPanel.add(new JLabel("Type:"));
        cardTypeCombo = new JComboBox<>(new String[]{"VISA", "MASTERCARD", "RUPAY"});
        cardPanel.add(cardTypeCombo);

        paymentDetailsPanel.add(cashPanel, "CASH");
        paymentDetailsPanel.add(upiPanel, "UPI");
        paymentDetailsPanel.add(cardPanel, "CARD");

        JButton checkoutBtn = new JButton("COMPLETE CHECKOUT & GENERATE BILL");
        checkoutBtn.setFont(new Font("Segoe UI", Font.BOLD, 15));
        checkoutBtn.setBackground(new Color(40, 167, 69));
        checkoutBtn.setForeground(Color.BLACK);
        checkoutBtn.setPreferredSize(new Dimension(200, 42));
        checkoutBtn.addActionListener(e -> handleCheckout());

        checkoutPanel.add(tenderSelector, BorderLayout.NORTH);
        checkoutPanel.add(paymentDetailsPanel, BorderLayout.CENTER);
        checkoutPanel.add(checkoutBtn, BorderLayout.SOUTH);

        JPanel rightBottom = new JPanel(new BorderLayout(5, 5));
        rightBottom.add(totalsCard, BorderLayout.NORTH);
        rightBottom.add(checkoutPanel, BorderLayout.SOUTH);
        bottomSection.add(rightBottom, BorderLayout.CENTER);

        panel.add(bottomSection, BorderLayout.SOUTH);
        return panel;
    }

    private void updatePaymentForm() {
        String mode = (String) paymentModeCombo.getSelectedItem();
        CardLayout cl = (CardLayout) paymentDetailsPanel.getLayout();
        cl.show(paymentDetailsPanel, mode);
        calculateChange();
    }

    private void calculateChange() {
        try {
            double tendered = Double.parseDouble(cashTenderedField.getText().trim());
            double total = billingService.getCurrentBill().getGrandTotal();
            double change = tendered - total;
            changeDueLabel.setText(String.format("Change Due: ₹%.2f", Math.max(0.0, change)));
            if (tendered < total) {
                changeDueLabel.setForeground(Color.RED);
            } else {
                changeDueLabel.setForeground(new Color(0, 128, 0));
            }
        } catch (NumberFormatException ignored) {
            changeDueLabel.setText("Change Due: ₹0.00");
        }
    }

    public void refreshCatalog() {
        catalogModel.setRowCount(0);
        String query = searchField != null ? searchField.getText() : "";
        List<Product> products = inventoryService.searchProducts(query);
        for (Product p : products) {
            catalogModel.addRow(new Object[]{
                    p.getId(),
                    p.getName(),
                    p.getCategoryName(),
                    String.format("%.2f", p.getBasePrice()),
                    p.getStockQuantity(),
                    String.format("%.0f%%", p.getTaxRate() * 100)
            });
        }
    }

    private void refreshCart() {
        cartModel.setRowCount(0);
        Bill current = billingService.getCurrentBill();
        for (BillItem item : current.getItems()) {
            cartModel.addRow(new Object[]{
                    item.getProduct().getName(),
                    String.format("%.2f", item.getUnitPrice()),
                    item.getQuantity(),
                    String.format("%.2f", item.getTaxAmount()),
                    String.format("%.2f", item.getDiscountAmount()),
                    String.format("%.2f", item.getLineTotal())
            });
        }
        updateSummaryLabels();
    }

    private void updateSummaryLabels() {
        Bill b = billingService.getCurrentBill();
        subtotalLabel.setText(String.format("₹%.2f", b.getSubtotal()));
        taxLabel.setText(String.format("₹%.2f", b.getTotalTax()));
        discountLabel.setText(String.format("₹%.2f", b.getTotalDiscount()));
        grandTotalLabel.setText(String.format("₹%.2f", b.getGrandTotal()));

        if ("CASH".equals(paymentModeCombo.getSelectedItem())) {
            cashTenderedField.setText(String.format("%.2f", b.getGrandTotal()));
            calculateChange();
        }
    }

    private void handleAddToCart() {
        int selectedRow = catalogTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select an item from the catalog first.",
                    "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String productId = (String) catalogModel.getValueAt(selectedRow, 0);
        int qty = (Integer) qtySpinner.getValue();
        DiscountPolicy policy = (DiscountPolicy) discountCombo.getSelectedItem();

        try {
            billingService.addItem(productId, qty, policy);
            refreshCart();
            qtySpinner.setValue(1);
        } catch (InsufficientStockException ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage() + "\nPlease adjust quantity or restock.",
                    "Stock Deficit", JOptionPane.ERROR_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handleCheckout() {
        Bill current = billingService.getCurrentBill();
        if (current.getItems().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Cart is empty. Please add items before checkout.",
                    "Empty Cart", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String mode = (String) paymentModeCombo.getSelectedItem();
        Payable paymentMethod;

        if ("CASH".equals(mode)) {
            double tendered;
            try {
                tendered = Double.parseDouble(cashTenderedField.getText().trim());
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Please enter a valid cash amount.", "Invalid Input", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (tendered < current.getGrandTotal()) {
                JOptionPane.showMessageDialog(this, "Tendered cash is less than the Grand Total!", "Short Tender", JOptionPane.ERROR_MESSAGE);
                return;
            }
            paymentMethod = new CashPayment(tendered);
        } else if ("UPI".equals(mode)) {
            String vpa = upiField.getText().trim();
            paymentMethod = new UPIPayment(vpa);
        } else {
            String card = cardField.getText().trim();
            String type = (String) cardTypeCombo.getSelectedItem();
            paymentMethod = new CardPayment(card, type);
        }

        final Payable finalPaymentMethod = paymentMethod;

        // Offload checkout & ACID database persistence to background SwingWorker
        SwingWorker<BillingService.CheckoutResult, Void> worker = new SwingWorker<>() {
            @Override
            protected BillingService.CheckoutResult doInBackground() throws Exception {
                return billingService.checkout(
                        finalPaymentMethod,
                        "receipts",
                        "SMART GROCERY SUPERMART",
                        "Cheeryal (V), Keesara (M), Hyderabad 501301",
                        "+91 910930986"
                );
            }

            @Override
            protected void done() {
                try {
                    BillingService.CheckoutResult result = get();

                    // Pop up Receipt Dialog (On-screen + 80mm Thermal + ESC/POS Hex)
                    Window parentWindow = SwingUtilities.getWindowAncestor(POSPanel.this);
                    Frame frame = parentWindow instanceof Frame ? (Frame) parentWindow : null;
                    ReceiptDialog dialog = new ReceiptDialog(frame, result.getBill(), result.getReceiptText(), result.getReceiptFile());
                    dialog.setVisible(true);

                    // Refresh views
                    refreshCatalog();
                    refreshCart();
                    tieredDiscountCheck.setSelected(false);
                    if (onDataUpdated != null) {
                        onDataUpdated.run();
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(POSPanel.this, "Checkout Failed: " + cause.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void promptSimulateBarcode() {
        String[] sampleCodes = {
                "P101 - Organic Whole Milk 1L",
                "P201 - Whole Wheat Atta 5kg",
                "P301 - Cold Pressed Orange Juice 1L",
                "P401 - Biodegradable Dishwash Gel 750ml",
                "P501 - Herbal Aloe Vera Shampoo 400ml",
                "P601 - Fresh Farm Tomatoes (1kg)",
                "P602 - Shimla Crisp Apples (1kg)",
                "Custom Barcode..."
        };

        String selected = (String) JOptionPane.showInputDialog(
                this,
                "Select a product barcode to simulate physical laser scan or type custom ID:",
                "UPOS Barcode Scanner Simulator",
                JOptionPane.QUESTION_MESSAGE,
                null,
                sampleCodes,
                sampleCodes[0]);

        if (selected != null) {
            String code;
            if (selected.equals("Custom Barcode...")) {
                code = JOptionPane.showInputDialog(this, "Enter Barcode / Product ID:");
            } else {
                code = selected.split(" - ")[0].trim();
            }
            if (code != null && !code.trim().isEmpty()) {
                BarcodeScannerHandler.getInstance().simulateScan(code.trim());
            }
        }
    }

    private void handleBarcodeScanned(String barcode) {
        SwingUtilities.invokeLater(() -> {
            Optional<Product> opt = inventoryService.getProductById(barcode);
            if (opt.isPresent()) {
                Product p = opt.get();
                try {
                    DiscountPolicy policy = (DiscountPolicy) discountCombo.getSelectedItem();
                    billingService.addItem(p.getId(), 1, policy);
                    refreshCart();
                    Toolkit.getDefaultToolkit().beep();
                    if (scannerStatusLabel != null) {
                        scannerStatusLabel.setText("[SCANNER BEEP]: Added " + p.getName() + " (" + p.getId() + ")");
                        scannerStatusLabel.setForeground(new Color(30, 130, 60));
                    }
                } catch (InsufficientStockException ex) {
                    Toolkit.getDefaultToolkit().beep();
                    if (scannerStatusLabel != null) {
                        scannerStatusLabel.setText("[STOCK DEFICIT]: " + ex.getMessage());
                        scannerStatusLabel.setForeground(new Color(200, 40, 40));
                    }
                } catch (Exception ex) {
                    if (scannerStatusLabel != null) {
                        scannerStatusLabel.setText("[ERROR]: " + ex.getMessage());
                        scannerStatusLabel.setForeground(new Color(200, 40, 40));
                    }
                }
            } else {
                Toolkit.getDefaultToolkit().beep();
                if (scannerStatusLabel != null) {
                    scannerStatusLabel.setText("[UNKNOWN BARCODE]: '" + barcode + "' not recognized in catalog.");
                    scannerStatusLabel.setForeground(new Color(200, 40, 40));
                }
            }
        });
    }

    // ==================== StockAlertListener Implementation ====================

    @Override
    public void onStockDepleted(StockAlertEvent event) {
        showAlertToast(event.getMessage(), StockAlertEvent.AlertType.OUT_OF_STOCK);
        updateScannerStatus(event.getMessage(), new Color(200, 40, 40));
        Toolkit.getDefaultToolkit().beep();
    }

    @Override
    public void onStockLow(StockAlertEvent event) {
        showAlertToast(event.getMessage(), StockAlertEvent.AlertType.LOW_STOCK);
        updateScannerStatus(event.getMessage(), new Color(200, 120, 0));
    }

    @Override
    public void onRestocked(StockAlertEvent event) {
        showAlertToast(event.getMessage(), StockAlertEvent.AlertType.RESTOCKED);
        updateScannerStatus(event.getMessage(), new Color(30, 130, 60));
    }

    private void showAlertToast(String message, StockAlertEvent.AlertType type) {
        // Cancel any existing toast
        if (toastTimer != null) {
            toastTimer.cancel();
        }
        if (alertToast != null) {
            alertToast.dispose();
        }

        // Create toast window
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

        // Position at top-right of POS panel
        Point pos = this.getLocationOnScreen();
        Dimension parentSize = this.getSize();
        Dimension toastSize = alertToast.getSize();
        alertToast.setLocation(pos.x + parentSize.width - toastSize.width - 20, pos.y + 80);

        alertToast.setVisible(true);

        // Auto-dismiss after 4 seconds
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

    private void updateScannerStatus(String message, Color color) {
        if (scannerStatusLabel != null) {
            scannerStatusLabel.setText(message);
            scannerStatusLabel.setForeground(color);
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
