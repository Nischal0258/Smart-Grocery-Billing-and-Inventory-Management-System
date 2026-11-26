package com.grocery.database;

import com.grocery.model.*;

import java.io.File;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages the embedded Relational Database in 3rd Normal Form (3NF)
 * with strict JDBC ACID Transaction Controls (setAutoCommit(false), commit(), rollback())
 * as specified in PPT Slide 7 and Slide 9.
 */
public class DatabaseManager {
    private static final String DB_URL = "jdbc:h2:./data/grocery_db;DB_CLOSE_DELAY=-1;AUTO_SERVER=TRUE";
    private static final String DB_USER = "sa";
    private static final String DB_PASS = "";

    private static DatabaseManager instance;

    private DatabaseManager() {
        new File("data").mkdirs();
        initSchema();
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }

    /**
     * Initializes the normalized 3NF relational schema.
     */
    private void initSchema() {
        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {

            // 1. Categories Table (3NF reference table)
            stmt.execute("CREATE TABLE IF NOT EXISTS categories (" +
                    "category_code VARCHAR(32) PRIMARY KEY, " +
                    "category_name VARCHAR(64) NOT NULL, " +
                    "tax_rate DOUBLE NOT NULL);");

            // 2. Products Table (Foreign Key to categories)
            stmt.execute("CREATE TABLE IF NOT EXISTS products (" +
                    "id VARCHAR(32) PRIMARY KEY, " +
                    "name VARCHAR(128) NOT NULL, " +
                    "category_code VARCHAR(32) NOT NULL REFERENCES categories(category_code), " +
                    "base_price DOUBLE NOT NULL, " +
                    "stock_quantity INT NOT NULL CHECK(stock_quantity >= 0), " +
                    "low_stock_threshold INT NOT NULL, " +
                    "extra_attr1 VARCHAR(128), " +
                    "extra_attr2 VARCHAR(128));");

            // 3. Users Table (Normalized staff credentials)
            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "username VARCHAR(64) PRIMARY KEY, " +
                    "password VARCHAR(128) NOT NULL, " +
                    "full_name VARCHAR(128) NOT NULL, " +
                    "role VARCHAR(32) NOT NULL);");

            // 4. Sales Orders Table (Parent transaction header)
            stmt.execute("CREATE TABLE IF NOT EXISTS sales_orders (" +
                    "bill_id VARCHAR(64) PRIMARY KEY, " +
                    "order_timestamp TIMESTAMP NOT NULL, " +
                    "cashier_username VARCHAR(64) NOT NULL, " +
                    "customer_identifier VARCHAR(128), " +
                    "subtotal DOUBLE NOT NULL, " +
                    "tax_amount DOUBLE NOT NULL, " +
                    "discount_amount DOUBLE NOT NULL, " +
                    "grand_total DOUBLE NOT NULL, " +
                    "payment_mode VARCHAR(32) NOT NULL, " +
                    "transaction_id VARCHAR(128));");

            // 5. Order Line Items Table (3NF decomposed line items)
            stmt.execute("CREATE TABLE IF NOT EXISTS order_line_items (" +
                    "line_id IDENTITY PRIMARY KEY, " +
                    "bill_id VARCHAR(64) NOT NULL REFERENCES sales_orders(bill_id) ON DELETE CASCADE, " +
                    "product_id VARCHAR(32) NOT NULL REFERENCES products(id), " +
                    "quantity INT NOT NULL, " +
                    "unit_price DOUBLE NOT NULL, " +
                    "tax_amount DOUBLE NOT NULL, " +
                    "discount_amount DOUBLE NOT NULL, " +
                    "line_total DOUBLE NOT NULL);");

            seedInitialData(conn);

        } catch (SQLException e) {
            System.err.println("Database schema initialization error: " + e.getMessage());
        }
    }

    private void seedInitialData(Connection conn) throws SQLException {
        // Seed categories
        String catSql = "MERGE INTO categories (category_code, category_name, tax_rate) KEY(category_code) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(catSql)) {
            insertCategory(ps, "PERISHABLE", "Perishable Goods", 0.05);
            insertCategory(ps, "PACKAGED", "Packaged Food", 0.12);
            insertCategory(ps, "BEVERAGE", "Beverages", 0.12);
            insertCategory(ps, "HOUSEHOLD", "Household Supplies", 0.18);
            insertCategory(ps, "PERSONAL_CARE", "Personal Care", 0.18);
            insertCategory(ps, "WEIGHED_PRODUCE", "Weighed Produce", 0.00);
        }

        // Seed users if empty
        try (Statement s = conn.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM users")) {
            if (rs.next() && rs.getInt(1) == 0) {
                String userSql = "INSERT INTO users (username, password, full_name, role) VALUES (?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(userSql)) {
                    insertUser(ps, "admin", "admin123", "Store Manager", "MANAGER");
                    insertUser(ps, "cashier1", "pass123", "T. Nischal", "CASHIER");
                    insertUser(ps, "cashier2", "cashier123", "Counter Staff", "CASHIER");
                }
            }
        }
    }

    private void insertCategory(PreparedStatement ps, String code, String name, double rate) throws SQLException {
        ps.setString(1, code);
        ps.setString(2, name);
        ps.setDouble(3, rate);
        ps.executeUpdate();
    }

    private void insertUser(PreparedStatement ps, String u, String p, String name, String r) throws SQLException {
        ps.setString(1, u);
        ps.setString(2, p);
        ps.setString(3, name);
        ps.setString(4, r);
        ps.executeUpdate();
    }

    /**
     * Executes a database operation within a single ACID transaction block.
     * Disables auto-commit, commits upon success, and completely rolls back on exception.
     */
    public interface TransactionOperation<T> {
        T run(Connection conn) throws Exception;
    }

    public <T> T executeTransaction(TransactionOperation<T> operation) throws Exception {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false); // Step: JDBC auto-commit is disabled
            try {
                T result = operation.run(conn);
                conn.commit(); // Step: ACID Unit committed
                return result;
            } catch (Exception e) {
                conn.rollback(); // Step: Complete rollback on error
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}
