package com.grocery.ui;

import com.grocery.model.User;
import com.grocery.service.AuthService;
import com.grocery.service.BillingService;
import com.grocery.service.InventoryService;
import com.grocery.service.ReportService;

import javax.swing.*;
import java.awt.*;
import java.util.Optional;

/**
 * Authentication window with role-based access validation.
 */
public class LoginFrame extends JFrame {
    private final AuthService authService;
    private final InventoryService inventoryService;
    private final BillingService billingService;
    private final ReportService reportService;

    private JTextField usernameField;
    private JPasswordField passwordField;

    public LoginFrame(AuthService authService,
                      InventoryService inventoryService,
                      BillingService billingService,
                      ReportService reportService) {
        this.authService = authService;
        this.inventoryService = inventoryService;
        this.billingService = billingService;
        this.reportService = reportService;

        setTitle("Smart Grocery POS - Secure Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(440, 310);
        setLocationRelativeTo(null);
        setResizable(false);

        initUI();
    }

    private void initUI() {
        setLayout(new BorderLayout());

        // Header Panel
        JPanel headerPanel = new JPanel(new GridLayout(2, 1));
        headerPanel.setBackground(new Color(24, 43, 73));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JLabel titleLabel = new JLabel("SMART GROCERY SYSTEM", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLabel.setForeground(Color.WHITE);

        JLabel subLabel = new JLabel("Sign In to Access POS & Inventory", SwingConstants.CENTER);
        subLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subLabel.setForeground(new Color(180, 205, 235));

        headerPanel.add(titleLabel);
        headerPanel.add(subLabel);
        add(headerPanel, BorderLayout.NORTH);

        // Center Form Panel
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Username:"), gbc);

        gbc.gridx = 1; gbc.gridy = 0;
        usernameField = new JTextField(15);
        formPanel.add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Password:"), gbc);

        gbc.gridx = 1; gbc.gridy = 1;
        passwordField = new JPasswordField(15);
        formPanel.add(passwordField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        JButton loginBtn = new JButton("LOGIN TO WORKSPACE");
        loginBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        loginBtn.setBackground(new Color(0, 123, 255));
        loginBtn.setForeground(Color.BLACK);
        loginBtn.setPreferredSize(new Dimension(200, 38));
        loginBtn.addActionListener(e -> attemptLogin());
        formPanel.add(loginBtn, gbc);

        add(formPanel, BorderLayout.CENTER);

        // Enter key triggers login
        getRootPane().setDefaultButton(loginBtn);
    }

    private void attemptLogin() {
        String u = usernameField.getText().trim();
        String p = new String(passwordField.getPassword()).trim();

        Optional<User> userOpt = authService.authenticate(u, p);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            billingService.initNewBill(user.getUsername(), "Walk-in Customer");
            dispose();

            SwingUtilities.invokeLater(() -> {
                MainDashboardFrame dashboard = new MainDashboardFrame(
                        authService, inventoryService, billingService, reportService);
                dashboard.setVisible(true);
            });
        } else {
            JOptionPane.showMessageDialog(this,
                    "Invalid username or password.\nPlease check your credentials.",
                    "Authentication Failed", JOptionPane.ERROR_MESSAGE);
        }
    }
}
