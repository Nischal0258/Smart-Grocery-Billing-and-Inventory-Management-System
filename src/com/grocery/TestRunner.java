package com.grocery;

import com.grocery.dao.*;
import com.grocery.database.*;
import com.grocery.discount.*;
import com.grocery.hardware.*;
import com.grocery.model.*;
import com.grocery.payment.*;
import com.grocery.service.*;
import com.grocery.util.ReceiptFormatter;

import java.io.File;
import java.sql.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Automated test suite verifying the business logic, OOP models,
 * persistence, discounts, payments, reporting, 3NF database schema,
 * ACID transaction rollbacks, pessimistic locking, and hardware peripherals.
 */
public class TestRunner {
    private static int testsPassed = 0;
    private static int testsTotal = 0;

    public static void main(String[] args) {
        System.out.println("==========================================================");
        System.out.println("SMART GROCERY SYSTEM - AUTOMATED VERIFICATION SUITE");
        System.out.println("==========================================================");

        try {
            testEncapsulationAndStockProtection();
            testInheritanceAndPolymorphicTaxes();
            testDiscountPolicies();
            testPaymentAbstraction();
            testBillingAndAtomicStockDeduction();
            testReportingAggregations();
            testUserAccountManagement();
            testDatabaseSchemaAnd3NF();
            testPessimisticRowLockingAndQueue();
            testAcidTransactionRollback();
            testBarcodeScannerInterface();
            testEscPosThermalPrinterProtocol();

            System.out.println("==========================================================");
            System.out.printf("RESULT: %d / %d TESTS PASSED SUCCESSFULLY!%n", testsPassed, testsTotal);
            System.out.println("==========================================================");
        } catch (Throwable t) {
            System.err.println("TEST SUITE FAILED WITH EXCEPTION:");
            t.printStackTrace();
            System.exit(1);
        }
    }

    private static void assertTrue(String testName, boolean condition) {
        testsTotal++;
        if (condition) {
            testsPassed++;
            System.out.println("  [PASS] " + testName);
        } else {
            System.err.println("  [FAIL] " + testName);
            throw new AssertionError("Assertion failed: " + testName);
        }
    }

    private static void testEncapsulationAndStockProtection() {
        System.out.println("\n--- 1. Testing Encapsulation & Stock Invariants ---");
        PerishableProduct milk = new PerishableProduct("TEST01", "Test Milk", 30.0, 10, 5, LocalDate.now().plusDays(3));

        // Test getters
        assertTrue("Getter returns correct base price", milk.getBasePrice() == 30.0);
        assertTrue("Initial stock level correct", milk.getStockQuantity() == 10);
        assertTrue("Not low stock when above threshold", !milk.isLowStock());

        // Test mutator validation
        try {
            milk.setStockQuantity(-5);
            assertTrue("Negative stock should throw exception", false);
        } catch (IllegalArgumentException e) {
            assertTrue("Encapsulation prevents negative stock", true);
        }

        // Test atomic deduction & InsufficientStockException
        try {
            milk.deductStock(3);
            assertTrue("Stock decremented by 3", milk.getStockQuantity() == 7);
            milk.deductStock(10); // Should fail
            assertTrue("Over-deduction should throw InsufficientStockException", false);
        } catch (InsufficientStockException e) {
            assertTrue("InsufficientStockException caught successfully", true);
        }
    }

    private static void testInheritanceAndPolymorphicTaxes() {
        System.out.println("\n--- 2. Testing Inheritance & Dynamic Taxes ---");
        Product p1 = new PerishableProduct("P1", "Milk", 30.0, 10, 2, LocalDate.now().plusDays(2));
        Product p2 = new PackagedFoodProduct("P2", "Noodles", 15.0, 10, 2, 70);
        Product p3 = new BeverageProduct("P3", "Soda", 40.0, 10, 2, 500, true);
        Product p4 = new HouseholdProduct("P4", "Detergent", 100.0, 10, 2, true);
        Product p5 = new PersonalCareProduct("P5", "Shampoo", 150.0, 10, 2, "Dove");
        Product p6 = new WeighedProduceProduct("P6", "Tomatoes", 40.0, 50, 10, 0.05, false, "Local Farm");
        Product p7 = new WeighedProduceProduct("P7", "Organic Apples", 150.0, 30, 5, 0.05, true, "Shimla");

        assertTrue("Perishable tax rate is 5%", Math.abs(p1.getTaxRate() - 0.05) < 0.001);
        assertTrue("Packaged food tax rate is 12%", Math.abs(p2.getTaxRate() - 0.12) < 0.001);
        assertTrue("Carbonated beverage tax rate is 18%", Math.abs(p3.getTaxRate() - 0.18) < 0.001);
        assertTrue("Household tax rate is 18%", Math.abs(p4.getTaxRate() - 0.18) < 0.001);
        assertTrue("Personal care tax rate is 18%", Math.abs(p5.getTaxRate() - 0.18) < 0.001);
        assertTrue("Regular produce tax rate is 0%", Math.abs(p6.getTaxRate() - 0.00) < 0.001);
        assertTrue("Organic produce tax rate is 5%", Math.abs(p7.getTaxRate() - 0.05) < 0.001);
        assertTrue("Weighed produce net price calculates tare weight correctly",
                Math.abs(((WeighedProduceProduct) p6).calculateNetPrice(2.05) - (2.00 * 40.0)) < 0.001);
    }

    private static void testDiscountPolicies() {
        System.out.println("\n--- 3. Testing Polymorphic Discount Policies ---");
        Product p = new HouseholdProduct("H1", "Dish Cleaner", 100.0, 50, 5, false);

        DiscountPolicy noDisc = new NoDiscount();
        assertTrue("NoDiscount yields 0", noDisc.calculateDiscount(p, 5) == 0.0);

        DiscountPolicy bulkDisc = new BulkDiscount(5, 0.10);
        assertTrue("Bulk discount not triggered below threshold", bulkDisc.calculateDiscount(p, 4) == 0.0);
        assertTrue("Bulk discount triggers 10% on 5 items (500 * 0.10 = 50)",
                Math.abs(bulkDisc.calculateDiscount(p, 5) - 50.0) < 0.01);

        DiscountPolicy seasonal = new SeasonalDiscount("Diwali", 0.15);
        assertTrue("Seasonal discount applies 15% (300 * 0.15 = 45)",
                Math.abs(seasonal.calculateDiscount(p, 3) - 45.0) < 0.01);

        DiscountPolicy loyalty = new MemberLoyaltyDiscount(0.05);
        assertTrue("Loyalty discount applies 5% (200 * 0.05 = 10)",
                Math.abs(loyalty.calculateDiscount(p, 2) - 10.0) < 0.01);

        CategoryDiscount catDisc = new CategoryDiscount("HOUSEHOLD", "Household", 0.20);
        assertTrue("Category discount matches HOUSEHOLD code",
                Math.abs(catDisc.calculateDiscount(p, 1) - 20.0) < 0.01);

        Product food = new PackagedFoodProduct("F1", "Rice", 50.0, 10, 2, 1000);
        assertTrue("Category discount ignores non-matching category",
                catDisc.calculateDiscount(food, 1) == 0.0);
    }

    private static void testPaymentAbstraction() {
        System.out.println("\n--- 4. Testing Payable Interface Implementations ---");

        Payable cash = new CashPayment(500.0);
        assertTrue("Cash succeeds when tender >= amount", cash.processPayment(420.0));
        assertTrue("Cash returns change due", ((CashPayment) cash).getChangeDue() == 80.0);

        Payable shortCash = new CashPayment(100.0);
        assertTrue("Cash fails when tender < amount", !shortCash.processPayment(250.0));

        Payable upi = new UPIPayment("user@oksbi");
        assertTrue("UPI payment settles successfully", upi.processPayment(350.0));
        assertTrue("UPI has valid transaction ID", upi.getTransactionId().startsWith("UPI-"));

        Payable card = new CardPayment("4111222233331234", "VISA");
        assertTrue("Card payment settles successfully", card.processPayment(890.0));
        assertTrue("Card captures last four digits", ((CardPayment) card).getCardLastFour().equals("1234"));
    }

    private static void testBillingAndAtomicStockDeduction() throws Exception {
        System.out.println("\n--- 5. Testing Billing & Stock Synchronization ---");

        File tmpProd = new File("data/test_products.csv");
        File tmpSales = new File("data/test_sales.csv");
        if (tmpProd.exists()) tmpProd.delete();
        if (tmpSales.exists()) tmpSales.delete();

        ProductDAO pDAO = new ProductDAO(tmpProd.getPath());
        SalesDAO sDAO = new SalesDAO(tmpSales.getPath());
        AlertService alertSvc = new AlertService();
        InventoryService invSvc = new InventoryService(pDAO, alertSvc);
        BillingService billSvc = new BillingService(invSvc, sDAO);

        Product testItem = invSvc.getProductById("P101").orElseThrow();
        int initialStock = testItem.getStockQuantity();

        billSvc.addItem("P101", 3, new BulkDiscount(5, 0.10));
        Bill bill = billSvc.getCurrentBill();
        assertTrue("Cart contains 1 item", bill.getItems().size() == 1);
        assertTrue("Line item total computed", bill.getGrandTotal() > 0);

        Payable cash = new CashPayment(500.0);
        BillingService.CheckoutResult result = billSvc.checkout(
                cash, "receipts", "TEST STORE", "Test Address", "12345");

        assertTrue("Checkout returns finalized bill", result.getBill().isFinalized());
        assertTrue("Receipt file created on disk", result.getReceiptFile().exists());

        // Stock deduction check
        Product postItem = invSvc.getProductById("P101").orElseThrow();
        assertTrue("Stock was reduced by exact quantity 3",
                postItem.getStockQuantity() == initialStock - 3);

        // Cleanup test files
        tmpProd.delete();
        tmpSales.delete();
    }

    private static void testReportingAggregations() {
        System.out.println("\n--- 6. Testing Sales Reporting Calculations ---");

        File tmpSales = new File("data/test_report_sales.csv");
        if (tmpSales.exists()) tmpSales.delete();

        SalesDAO sDAO = new SalesDAO(tmpSales.getPath());
        ReportService reportSvc = new ReportService(sDAO);

        // Create dummy bill
        Bill b = new Bill("INV-TEST", "cashier1", "John");
        Product p = new PackagedFoodProduct("P201", "Maggi", 14.0, 100, 10, 70);
        b.addItem(new BillItem(p, 4, 0.0));
        b.finalizeBill("CASH", "CSH-101");
        sDAO.appendBill(b);

        ReportService.DailySummary daily = reportSvc.getDailySummary(LocalDate.now());
        assertTrue("Daily report logs 1 transaction", daily.transactionCount == 1);
        assertTrue("Daily report captures correct revenue", daily.totalRevenue > 0);

        ReportService.WeeklySummary weekly = reportSvc.getWeeklySummary(LocalDate.now());
        assertTrue("Weekly aggregation records revenue", weekly.totalRevenue > 0);

        ReportService.MonthlySummary monthly = reportSvc.getMonthlySummary(YearMonth.now());
        assertTrue("Monthly aggregation records transaction", monthly.totalTransactions == 1);

        tmpSales.delete();
    }

    private static void testUserAccountManagement() {
        System.out.println("\n--- 7. Testing User Account Management ---");

        File tmpUsers = new File("data/test_users.csv");
        if (tmpUsers.exists()) tmpUsers.delete();

        UserDAO userDAO = new UserDAO(tmpUsers.getPath());
        AuthService authSvc = new AuthService(userDAO);

        // Login as manager
        assertTrue("Manager login succeeds", authSvc.authenticate("admin", "admin123").isPresent());
        assertTrue("Manager privileges recognized", authSvc.isManagerLoggedIn());

        // Create cashier
        boolean created = authSvc.createUser("newstaff", "pass999", "New Staff", UserRole.CASHIER);
        assertTrue("Manager can create new cashier", created);
        assertTrue("New cashier exists in directory", userDAO.findByUsername("newstaff").isPresent());

        // Delete cashier
        boolean deleted = authSvc.deleteUser("newstaff");
        assertTrue("Manager can delete cashier", deleted);
        assertTrue("Deleted cashier no longer exists", userDAO.findByUsername("newstaff").isEmpty());

        // Self-delete prevention
        try {
            authSvc.deleteUser("admin");
            assertTrue("Self-deletion of manager should fail", false);
        } catch (IllegalArgumentException e) {
            assertTrue("Self-deletion blocked successfully", true);
        }

        tmpUsers.delete();
    }

    private static void testDatabaseSchemaAnd3NF() throws Exception {
        System.out.println("\n--- 8. Testing 3NF Relational Database Schema & Foreign Keys ---");
        DatabaseManager db = DatabaseManager.getInstance();

        try (Connection conn = db.getConnection()) {
            // Verify tables exist
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getTables(null, null, "CATEGORIES", null)) {
                assertTrue("Table 'categories' exists in 3NF schema", rs.next());
            }
            try (ResultSet rs = meta.getTables(null, null, "PRODUCTS", null)) {
                assertTrue("Table 'products' exists in 3NF schema", rs.next());
            }
            try (ResultSet rs = meta.getTables(null, null, "SALES_ORDERS", null)) {
                assertTrue("Table 'sales_orders' exists in 3NF schema", rs.next());
            }
            try (ResultSet rs = meta.getTables(null, null, "ORDER_LINE_ITEMS", null)) {
                assertTrue("Table 'order_line_items' exists in 3NF schema", rs.next());
            }

            // Verify categories count >= 6 (including WEIGHED_PRODUCE)
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM categories")) {
                assertTrue("Categories count query executes", rs.next());
                assertTrue("Seeded with at least 6 categories", rs.getInt(1) >= 6);
            }

            // Verify foreign key integrity constraint
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO products (id, name, category_code, base_price, stock_quantity, low_stock_threshold) " +
                    "VALUES ('BAD_PROD', 'Ghost Item', 'NON_EXISTENT_CAT', 99.0, 10, 2)")) {
                ps.executeUpdate();
                assertTrue("Inserting invalid category foreign key should fail", false);
            } catch (SQLException sqle) {
                assertTrue("Foreign key constraint prevents orphaned products", true);
            }
        }
    }

    private static void testPessimisticRowLockingAndQueue() throws Exception {
        System.out.println("\n--- 9. Testing Pessimistic Row-Level Locking (SELECT ... FOR UPDATE) ---");
        PessimisticLockManager lockMgr = PessimisticLockManager.getInstance();
        String testProdId = "P999_TEST";

        // Step 1: Cashier A acquires lock
        boolean lockedA = lockMgr.acquireLock(testProdId, "CashierA", 500);
        assertTrue("Cashier A acquires exclusive row lock", lockedA);
        assertTrue("Product is reported locked", lockMgr.isLocked(testProdId));
        assertTrue("Lock holder is Cashier A", "CashierA".equals(lockMgr.getLockHolder(testProdId)));

        // Step 2: Cashier B attempts lock with short timeout (collision expected)
        boolean lockedB = lockMgr.acquireLock(testProdId, "CashierB", 100);
        assertTrue("Cashier B is blocked and timed out due to exclusive lock", !lockedB);

        // Step 3: Cashier A releases lock
        lockMgr.releaseLock(testProdId, "CashierA");
        assertTrue("Product lock released", !lockMgr.isLocked(testProdId));

        // Step 4: Now Cashier B can acquire lock
        boolean lockedB2 = lockMgr.acquireLock(testProdId, "CashierB", 500);
        assertTrue("Cashier B now successfully acquires released lock", lockedB2);
        lockMgr.releaseLock(testProdId, "CashierB");
    }

    private static void testAcidTransactionRollback() throws Exception {
        System.out.println("\n--- 10. Testing ACID Transaction Atomicity & Rollback ---");
        DatabaseManager db = DatabaseManager.getInstance();

        // Ensure clean test product
        try (Connection conn = db.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "MERGE INTO products (id, name, category_code, base_price, stock_quantity, low_stock_threshold) " +
                    "KEY(id) VALUES ('ACID_PROD', 'ACID Test Milk', 'PERISHABLE', 50.0, 10, 2)")) {
                ps.executeUpdate();
            }
        }

        // Test deliberate failure inside transaction block
        boolean caughtExpected = false;
        try {
            db.executeTransaction(conn -> {
                // Step 1: deduct 5
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE products SET stock_quantity = stock_quantity - 5 WHERE id = 'ACID_PROD'")) {
                    ps.executeUpdate();
                }

                // Step 2: Simulate failure mid-transaction
                if (true) {
                    throw new IllegalStateException("Simulated power outage / hardware fault!");
                }
                return null;
            });
        } catch (IllegalStateException e) {
            caughtExpected = true;
        }

        assertTrue("Transaction threw simulated exception", caughtExpected);

        // Verify stock rolled back to 10 (not 5)
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT stock_quantity FROM products WHERE id = 'ACID_PROD'")) {
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue("Product record found", rs.next());
                assertTrue("ACID Rollback preserved original stock invariant (stock=10)", rs.getInt(1) == 10);
            }
        }

        // Test successful commit
        db.executeTransaction(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE products SET stock_quantity = stock_quantity - 3 WHERE id = 'ACID_PROD'")) {
                ps.executeUpdate();
            }
            return null;
        });

        // Verify stock committed to 7
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT stock_quantity FROM products WHERE id = 'ACID_PROD'")) {
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue("Product record found after commit", rs.next());
                assertTrue("ACID Commit updated stock invariant (stock=7)", rs.getInt(1) == 7);
            }
        }
    }

    private static void testBarcodeScannerInterface() {
        System.out.println("\n--- 11. Testing UnifiedPOS / JavaPOS Barcode Scanner Interface ---");
        BarcodeScannerHandler scanner = BarcodeScannerHandler.getInstance();
        final String[] received = new String[1];
        BarcodeScannerHandler.BarcodeListener listener = code -> received[0] = code;

        scanner.addListener(listener);
        scanner.simulateScan("P101");
        assertTrue("Barcode listener intercepted simulated scan", "P101".equals(received[0]));

        scanner.simulateScan("P601");
        assertTrue("Barcode listener intercepts produce item barcode", "P601".equals(received[0]));
        scanner.removeListener(listener);
    }

    private static void testEscPosThermalPrinterProtocol() throws Exception {
        System.out.println("\n--- 12. Testing ESC/POS Thermal Receipt Raw Byte Protocol ---");
        EscPosEncoder encoder = new EscPosEncoder();

        Bill bill = new Bill("B_ESCPOS_101", "cashier1", "Faculty Evaluator");
        Product p = new PerishableProduct("P101", "Organic Whole Milk", 32.0, 10, 2, LocalDate.now().plusDays(2));
        bill.addItem(new BillItem(p, 2, 0.0));
        bill.finalizeBill("CASH", "CSH-555");

        byte[] rawBytes = encoder.encodeReceipt(bill, "SMART GROCERY SUPERMART", "Hyderabad", "910930986");

        assertTrue("ESC/POS byte stream generated", rawBytes != null && rawBytes.length > 50);

        // Verify ESC @ (0x1B, 0x40) Initialize
        assertTrue("Starts with ESC @ (Init)", rawBytes[0] == 0x1B && rawBytes[1] == 0x40);

        // Verify GS V (0x1D, 0x56, 0x42) Cut Command is present near the end
        boolean hasCut = false;
        for (int i = 0; i < rawBytes.length - 2; i++) {
            if (rawBytes[i] == 0x1D && rawBytes[i+1] == 0x56) {
                hasCut = true;
                break;
            }
        }
        assertTrue("Contains GS V thermal paper cut sequence", hasCut);

        // Verify GS k (0x1D, 0x6B) Barcode Command is present
        boolean hasBarcode = false;
        for (int i = 0; i < rawBytes.length - 2; i++) {
            if (rawBytes[i] == 0x1D && rawBytes[i+1] == 0x6B) {
                hasBarcode = true;
                break;
            }
        }
        assertTrue("Contains GS k Code128 thermal barcode command", hasBarcode);

        // Verify Hex Dump Generation
        String hex = encoder.toFormattedHexDump(rawBytes);
        assertTrue("Hex dump contains offset formatting", hex.contains("000000:"));
        assertTrue("Hex dump contains ESC token representation", hex.contains("<ESC>"));
    }
}
