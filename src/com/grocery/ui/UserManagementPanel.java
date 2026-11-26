package com.grocery.ui;

import com.grocery.model.User;
import com.grocery.model.UserRole;
import com.grocery.service.AuthService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Administrative panel for Store Managers to create and delete cashier and supervisor accounts.
 */
public class UserManagementPanel extends JPanel {
    private final AuthService authService;
    private DefaultTableModel userModel;
    private JTable userTable;

    public UserManagementPanel(AuthService authService) {
        this.authService = authService;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        initUI();
        refreshUsers();
    }

    private void initUI() {
        // Top Banner
        JPanel banner = new JPanel(new BorderLayout());
        banner.setBackground(new Color(245, 247, 250));
        banner.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JLabel title = new JLabel("System User Account Management (Manager Security Clearance)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 14));
        banner.add(title, BorderLayout.WEST);
        add(banner, BorderLayout.NORTH);

        // User Table
        String[] cols = {"Username", "Full Name", "Access Role", "Privileges"};
        userModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) { return false; }
        };
        userTable = new JTable(userModel);
        userTable.setRowHeight(26);
        userTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(userTable), BorderLayout.CENTER);

        // Bottom Controls: Create & Delete
        JPanel bottomPanel = new JPanel(new BorderLayout(10, 10));

        // Create User Form Panel
        JPanel createForm = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        createForm.setBorder(BorderFactory.createTitledBorder("Add New Staff Account"));

        JTextField usernameField = new JTextField(10);
        JPasswordField passwordField = new JPasswordField(10);
        JTextField fullNameField = new JTextField(12);
        JComboBox<UserRole> roleCombo = new JComboBox<>(UserRole.values());

        JButton addBtn = new JButton("Create User");
        addBtn.setBackground(new Color(40, 167, 69));
        addBtn.setForeground(Color.BLACK);
        addBtn.addActionListener(e -> {
            try {
                String u = usernameField.getText().trim();
                String p = new String(passwordField.getPassword()).trim();
                String name = fullNameField.getText().trim();
                UserRole role = (UserRole) roleCombo.getSelectedItem();

                if (u.isEmpty() || p.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Username and password cannot be empty.",
                            "Validation Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                boolean created = authService.createUser(u, p, name, role);
                if (created) {
                    JOptionPane.showMessageDialog(this, "User [" + u + "] created successfully!",
                            "Success", JOptionPane.INFORMATION_MESSAGE);
                    usernameField.setText("");
                    passwordField.setText("");
                    fullNameField.setText("");
                    refreshUsers();
                } else {
                    JOptionPane.showMessageDialog(this, "Username already exists. Choose a different one.",
                            "Duplicate User", JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        createForm.add(new JLabel("Username:"));
        createForm.add(usernameField);
        createForm.add(new JLabel("Password:"));
        createForm.add(passwordField);
        createForm.add(new JLabel("Full Name:"));
        createForm.add(fullNameField);
        createForm.add(new JLabel("Role:"));
        createForm.add(roleCombo);
        createForm.add(addBtn);

        // Delete Button Panel
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        JButton deleteBtn = new JButton("Delete Selected User Account");
        deleteBtn.setBackground(new Color(220, 53, 69));
        deleteBtn.setForeground(Color.BLACK);
        deleteBtn.addActionListener(e -> {
            int row = userTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Please select a user to delete.",
                        "Notice", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String selectedUsername = (String) userModel.getValueAt(row, 0);

            int confirm = JOptionPane.showConfirmDialog(this,
                    "Are you sure you want to delete user account [" + selectedUsername + "]?",
                    "Confirm Deletion", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    boolean deleted = authService.deleteUser(selectedUsername);
                    if (deleted) {
                        JOptionPane.showMessageDialog(this, "User [" + selectedUsername + "] deleted successfully.");
                        refreshUsers();
                    } else {
                        JOptionPane.showMessageDialog(this, "Could not delete user account.", "Error", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Operation Blocked", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        actionPanel.add(deleteBtn);

        bottomPanel.add(createForm, BorderLayout.CENTER);
        bottomPanel.add(actionPanel, BorderLayout.SOUTH);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    public void refreshUsers() {
        userModel.setRowCount(0);
        List<User> users = authService.listAllUsers();
        for (User u : users) {
            String priv = u.isManager() ? "Full System Access (POS, Stock, Reports, Users)" : "Checkout POS Operations Only";
            userModel.addRow(new Object[]{
                    u.getUsername(),
                    u.getFullName(),
                    u.getRole().name(),
                    priv
            });
        }
    }
}
