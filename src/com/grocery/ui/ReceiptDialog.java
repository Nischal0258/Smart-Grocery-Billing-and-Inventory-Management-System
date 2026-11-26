package com.grocery.ui;

import com.grocery.hardware.EscPosEncoder;
import com.grocery.model.Bill;
import com.grocery.model.BillItem;
import com.grocery.util.ReceiptFormatter;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;

/**
 * Enhanced Invoice & Thermal Receipt Dialog.
 * Implements Slide 8 and Slide 9:
 * 1. Standard A4/Letter monospaced tax invoice view.
 * 2. Authentic 80mm monochrome thermal tape emulation with barcode & cut lines.
 * 3. Raw ESC/POS binary command stream inspector with hex dump annotations.
 * 4. Hardware export of raw .bin/.escpos byte sequence for direct thermal printers.
 */
public class ReceiptDialog extends JDialog {
    private final Bill bill;
    private final String receiptText;
    private final File autoSavedFile;
    private final EscPosEncoder escPosEncoder = new EscPosEncoder();
    private byte[] rawEscPosBytes;

    public ReceiptDialog(Frame owner, Bill bill, String receiptText, File autoSavedFile) {
        super(owner, "Tax Invoice & ESC/POS Thermal Protocol - " + bill.getBillId(), true);
        this.bill = bill;
        this.receiptText = receiptText;
        this.autoSavedFile = autoSavedFile;

        try {
            this.rawEscPosBytes = escPosEncoder.encodeReceipt(
                    bill,
                    "SMART GROCERY SUPERMART",
                    "Cheeryal (V), Keesara (M), Hyderabad 501301",
                    "+91 910930986"
            );
        } catch (IOException e) {
            this.rawEscPosBytes = new byte[0];
        }

        initUI();
    }

    private void initUI() {
        setSize(640, 720);
        setMinimumSize(new Dimension(580, 620));
        setLocationRelativeTo(getOwner());
        setLayout(new BorderLayout(10, 10));

        // Header Banner
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(24, 43, 73));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel titleLabel = new JLabel("INVOICE GENERATED & ENCODED SUCCESSFULLY");
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        titleLabel.setForeground(Color.WHITE);

        JLabel subLabel = new JLabel("Invoice #" + bill.getBillId() + " | Hardware ESC/POS Stream: " +
                rawEscPosBytes.length + " bytes encoded");
        subLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subLabel.setForeground(new Color(180, 205, 235));

        JPanel titleBlock = new JPanel(new GridLayout(2, 1));
        titleBlock.setOpaque(false);
        titleBlock.add(titleLabel);
        titleBlock.add(subLabel);
        headerPanel.add(titleBlock, BorderLayout.WEST);

        add(headerPanel, BorderLayout.NORTH);

        // Tabbed View
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        // Tab 1: Standard Tax Invoice
        JTextArea standardArea = new JTextArea(receiptText);
        standardArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        standardArea.setEditable(false);
        standardArea.setBackground(new Color(250, 250, 250));
        standardArea.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        tabbedPane.addTab("Standard Invoice", new JScrollPane(standardArea));

        // Tab 2: 80mm Thermal Receipt Simulation
        JPanel thermalTapePanel = createThermalTapeView();
        JScrollPane thermalScroll = new JScrollPane(thermalTapePanel);
        thermalScroll.getVerticalScrollBar().setUnitIncrement(16);
        tabbedPane.addTab("80mm Thermal Tape Emulation", thermalScroll);

        // Tab 3: ESC/POS Raw Binary Hex Dump
        String hexDump = escPosEncoder.toFormattedHexDump(rawEscPosBytes);
        JTextArea hexArea = new JTextArea(hexDump);
        hexArea.setFont(new Font("Consolas", Font.PLAIN, 11));
        hexArea.setEditable(false);
        hexArea.setBackground(new Color(245, 247, 250));
        hexArea.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        tabbedPane.addTab("ESC/POS Binary Protocol (Hex Dump)", new JScrollPane(hexArea));

        add(tabbedPane, BorderLayout.CENTER);

        // Action Buttons Panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttonPanel.setBackground(Color.WHITE);

        JButton saveBtn = new JButton("Save Text As...");
        saveBtn.addActionListener(e -> saveCustomLocation());

        JButton exportBinBtn = new JButton("Export ESC/POS Binary (.bin)");
        exportBinBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        exportBinBtn.setBackground(new Color(230, 240, 255));
        exportBinBtn.setToolTipText("Export raw byte sequence for Epson/Star thermal receipt printer");
        exportBinBtn.addActionListener(e -> exportBinaryEscPos());

        JButton printBtn = new JButton("Print Receipt");
        printBtn.setBackground(new Color(40, 167, 69));
        printBtn.setForeground(Color.BLACK);
        printBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        printBtn.addActionListener(e -> {
            boolean success = ReceiptFormatter.printReceipt(receiptText);
            if (success) {
                JOptionPane.showMessageDialog(this, "Receipt sent to printer subsystem.", "Printing", JOptionPane.INFORMATION_MESSAGE);
            }
        });

        JButton closeBtn = new JButton("Close");
        closeBtn.addActionListener(e -> dispose());

        buttonPanel.add(saveBtn);
        buttonPanel.add(exportBinBtn);
        buttonPanel.add(printBtn);
        buttonPanel.add(closeBtn);

        add(buttonPanel, BorderLayout.SOUTH);
    }

    /**
     * Creates an authentic 80mm white paper thermal tape graphic simulation.
     */
    private JPanel createThermalTapeView() {
        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 15));
        wrapper.setBackground(new Color(230, 233, 238));

        JPanel tape = new JPanel();
        tape.setLayout(new BoxLayout(tape, BoxLayout.Y_AXIS));
        tape.setPreferredSize(new Dimension(360, 680));
        tape.setBackground(Color.WHITE);
        tape.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 205, 215), 1),
                BorderFactory.createEmptyBorder(16, 20, 16, 20)));

        // Cut Line Top
        JLabel cutTop = new JLabel("- - - - - - - - - - - - - - - - [ FEED & CUT ] - - - - - - - - - - - - - - - -", SwingConstants.CENTER);
        cutTop.setFont(new Font("Monospaced", Font.PLAIN, 10));
        cutTop.setForeground(Color.GRAY);
        cutTop.setAlignmentX(Component.CENTER_ALIGNMENT);
        tape.add(cutTop);
        tape.add(Box.createVerticalStrut(10));

        // Store Header
        JLabel storeName = new JLabel("SMART GROCERY SUPERMART", SwingConstants.CENTER);
        storeName.setFont(new Font("Segoe UI", Font.BOLD, 15));
        storeName.setAlignmentX(Component.CENTER_ALIGNMENT);
        tape.add(storeName);

        JLabel storeAddr = new JLabel("Cheeryal (V), Keesara (M), Hyderabad 501301", SwingConstants.CENTER);
        storeAddr.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        storeAddr.setAlignmentX(Component.CENTER_ALIGNMENT);
        tape.add(storeAddr);

        JLabel projectCredit = new JLabel("GCET CSE | PBL | T. Nischal (25R11A05C4)", SwingConstants.CENTER);
        projectCredit.setFont(new Font("Segoe UI", Font.BOLD, 10));
        projectCredit.setForeground(new Color(40, 70, 130));
        projectCredit.setAlignmentX(Component.CENTER_ALIGNMENT);
        tape.add(projectCredit);

        tape.add(Box.createVerticalStrut(8));
        tape.add(createDividerLine());
        tape.add(Box.createVerticalStrut(8));

        // Invoice Meta
        tape.add(createThermalRow("INVOICE #:", bill.getBillId(), true));
        tape.add(createThermalRow("DATE/TIME:", bill.getTimestamp() != null ?
                bill.getTimestamp().format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")) : "N/A", false));
        tape.add(createThermalRow("CASHIER  :", bill.getCashierUsername(), false));
        tape.add(createThermalRow("PAYMENT  :", bill.getPaymentMode(), false));

        tape.add(Box.createVerticalStrut(8));
        tape.add(createDividerLine());
        tape.add(Box.createVerticalStrut(8));

        // Items
        tape.add(createThermalRow("ITEM", "QTY x PRICE       TOTAL", true));
        for (BillItem it : bill.getItems()) {
            String name = it.getProduct().getName();
            if (name.length() > 16) name = name.substring(0, 14) + "..";
            String right = it.getQuantity() + "x" + String.format("%.0f", it.getUnitPrice()) +
                    "  Rs." + String.format("%.2f", it.getLineTotal());
            tape.add(createThermalRow(name, right, false));
        }

        tape.add(Box.createVerticalStrut(8));
        tape.add(createDividerLine());
        tape.add(Box.createVerticalStrut(8));

        // Totals
        tape.add(createThermalRow("SUBTOTAL:", String.format("Rs. %.2f", bill.getSubtotal()), false));
        tape.add(createThermalRow("TAX (GST):", String.format("Rs. %.2f", bill.getTotalTax()), false));
        if (bill.getTotalDiscount() > 0) {
            tape.add(createThermalRow("DISCOUNT:", String.format("-Rs. %.2f", bill.getTotalDiscount()), false));
        }
        tape.add(Box.createVerticalStrut(4));
        tape.add(createThermalRow("GRAND TOTAL:", String.format("Rs. %.2f", bill.getGrandTotal()), true));

        tape.add(Box.createVerticalStrut(14));

        // Thermal Barcode Component
        JPanel barcodeCanvas = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

                int w = getWidth();
                int h = getHeight() - 16;
                int startX = (w - 220) / 2;

                // Draw mock Code128 bars
                int[] pattern = {2,1,1,3,1,2,3,1,1,2,1,3,2,1,1,2,3,1,1,3,2,1,1,2,3,1,2,1,1,3,1,2,1,3,2,1,1,2,3,1};
                g2.setColor(Color.BLACK);
                int currX = startX;
                for (int i = 0; i < pattern.length; i++) {
                    int barW = pattern[i];
                    if (i % 2 == 0) {
                        g2.fillRect(currX, 4, barW * 2, h);
                    }
                    currX += barW * 2;
                }

                // Text under barcode
                g2.setFont(new Font("Consolas", Font.BOLD, 12));
                FontMetrics fm = g2.getFontMetrics();
                String code = "*" + bill.getBillId() + "*";
                int textX = (w - fm.stringWidth(code)) / 2;
                g2.drawString(code, textX, getHeight() - 2);
            }
        };
        barcodeCanvas.setPreferredSize(new Dimension(320, 65));
        barcodeCanvas.setMaximumSize(new Dimension(320, 65));
        barcodeCanvas.setBackground(Color.WHITE);
        barcodeCanvas.setAlignmentX(Component.CENTER_ALIGNMENT);
        tape.add(barcodeCanvas);

        tape.add(Box.createVerticalStrut(10));
        JLabel thanks = new JLabel("*** THANK YOU FOR SHOPPING ***", SwingConstants.CENTER);
        thanks.setFont(new Font("Segoe UI", Font.BOLD, 11));
        thanks.setAlignmentX(Component.CENTER_ALIGNMENT);
        tape.add(thanks);

        tape.add(Box.createVerticalStrut(10));
        // Cut Line Bottom
        JLabel cutBottom = new JLabel("- - - - - - - - - - - - - - - - [ FEED & CUT ] - - - - - - - - - - - - - - - -", SwingConstants.CENTER);
        cutBottom.setFont(new Font("Monospaced", Font.PLAIN, 10));
        cutBottom.setForeground(Color.GRAY);
        cutBottom.setAlignmentX(Component.CENTER_ALIGNMENT);
        tape.add(cutBottom);

        wrapper.add(tape);
        return wrapper;
    }

    private JPanel createThermalRow(String left, String right, boolean isBold) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(320, 20));

        Font font = new Font("Consolas", isBold ? Font.BOLD : Font.PLAIN, 12);
        JLabel lblLeft = new JLabel(left);
        lblLeft.setFont(font);

        JLabel lblRight = new JLabel(right);
        lblRight.setFont(font);

        p.add(lblLeft, BorderLayout.WEST);
        p.add(lblRight, BorderLayout.EAST);
        return p;
    }

    private JComponent createDividerLine() {
        JSeparator sep = new JSeparator(SwingConstants.HORIZONTAL);
        sep.setMaximumSize(new Dimension(320, 2));
        sep.setForeground(new Color(180, 180, 180));
        return sep;
    }

    private void exportBinaryEscPos() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("RECEIPT_" + bill.getBillId() + ".bin"));
        int ret = chooser.showSaveDialog(this);
        if (ret == JFileChooser.APPROVE_OPTION) {
            File dest = chooser.getSelectedFile();
            try {
                escPosEncoder.exportToFile(rawEscPosBytes, dest);
                JOptionPane.showMessageDialog(this,
                        "Exported " + rawEscPosBytes.length + " ESC/POS raw bytes successfully to:\n" +
                                dest.getAbsolutePath(),
                        "ESC/POS Exported", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error exporting ESC/POS file: " + ex.getMessage(),
                        "Export Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void saveCustomLocation() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("RECEIPT_" + bill.getBillId() + ".txt"));
        int ret = chooser.showSaveDialog(this);
        if (ret == JFileChooser.APPROVE_OPTION) {
            File dest = chooser.getSelectedFile();
            try {
                ReceiptFormatter.saveReceiptToFile(bill, receiptText, dest.getParent());
                JOptionPane.showMessageDialog(this, "Saved successfully to: " + dest.getAbsolutePath(),
                        "Receipt Saved", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error saving file: " + ex.getMessage(),
                        "Save Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
