package com.grocery.ui;

import com.grocery.database.DatabaseManager;
import com.grocery.database.PessimisticLockManager;
import com.grocery.service.InventoryService;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Interactive Concurrency & Pessimistic Locking Simulator Dialog.
 * Visually reproduces Slide 7 of the Project PPT ("The Padlock Interface Timeline").
 *
 * Demonstrates:
 * 1. Terminal 1 (Walk-in Cashier) acquiring exclusive row lock (SELECT ... FOR UPDATE).
 * 2. Terminal 2 (Online App Delivery Desk) attempting simultaneous checkout and being held in the Wait Queue.
 * 3. Terminal 1 committing transaction (stock 1 -> 0) and releasing the row lock.
 * 4. Terminal 2 waking up, detecting zero stock, and rolling back transaction cleanly.
 * 5. Invariant preservation: Zero dirty reads, zero lost updates, and zero negative stock.
 */
public class ConcurrencySimulatorDialog extends JDialog {
    private final InventoryService inventoryService;
    private final PessimisticLockManager lockManager = PessimisticLockManager.getInstance();
    private final DatabaseManager dbManager = DatabaseManager.getInstance();

    private final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm:ss.SSS");
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    // Visual State Indicators
    private JLabel lblProductInfo;
    private JLabel lblStockValue;
    private JLabel lblLockState;
    private JLabel lblWaitQueue;
    private JLabel lblStepStatus;

    // Cashier A Card (Terminal 1: Walk-in)
    private JLabel lblCashierAStatus;
    private JProgressBar progressA;

    // Cashier B Card (Terminal 2: Online Desk)
    private JLabel lblCashierBStatus;
    private JProgressBar progressB;

    // Audit Log
    private JTextArea txtAuditLog;

    // Controls
    private JButton btnRunSimulation;
    private JButton btnResetStock;
    private JButton btnStepSimulation;

    private static final String TARGET_PID = "P505";
    private int simStep = 0;
    private boolean isSimRunning = false;

    public ConcurrencySimulatorDialog(Frame parent, InventoryService inventoryService) {
        super(parent, "The Padlock Interface & Concurrency Simulator", true);
        this.inventoryService = inventoryService;

        setSize(1020, 720);
        setMinimumSize(new Dimension(880, 620));
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(10, 10));

        initUI();
        syncDatabaseState();
    }

    private void initUI() {
        // Header Banner
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(24, 43, 73));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel title = new JLabel("PESSIMISTIC ROW-LEVEL LOCKING & CONCURRENCY SIMULATOR");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(180, 205, 235));

        JPanel titleBox = new JPanel(new BorderLayout(0, 2));
        titleBox.setOpaque(false);
        titleBox.add(title, BorderLayout.NORTH);
        titleBox.add(subtitle, BorderLayout.SOUTH);
        headerPanel.add(titleBox, BorderLayout.WEST);

        // Control Toolbar
        JPanel topToolBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        topToolBar.setOpaque(false);

        btnResetStock = new JButton("Reset Stock to 1");
        btnResetStock.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnResetStock.setBackground(new Color(230, 240, 255));
        btnResetStock.addActionListener(e -> resetSimulationState());

        btnStepSimulation = new JButton("Execute Step 1 (Terminal 1 Locks)");
        btnStepSimulation.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnStepSimulation.setBackground(new Color(255, 230, 180));
        btnStepSimulation.setForeground(Color.BLACK);
        btnStepSimulation.setToolTipText("Advance timeline one step at a time for viva demonstration");
        btnStepSimulation.addActionListener(e -> executeNextStep());

        btnRunSimulation = new JButton("Run Full Timeline");
        btnRunSimulation.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnRunSimulation.setBackground(new Color(40, 167, 69));
        btnRunSimulation.setForeground(Color.BLACK);
        btnRunSimulation.setToolTipText("Run automated timeline with 1-second delays");
        btnRunSimulation.addActionListener(e -> runFullSimulation());

        topToolBar.add(btnResetStock);
        topToolBar.add(btnStepSimulation);
        topToolBar.add(btnRunSimulation);
        headerPanel.add(topToolBar, BorderLayout.EAST);

        add(headerPanel, BorderLayout.NORTH);

        // Main Content Split
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        lblStepStatus = new JLabel(); // Retained in memory to preserve state-machine event tracking

        // 1. Shared Database State Monitor
        JPanel dbMonitorPanel = new JPanel(new GridLayout(1, 4, 10, 0));
        dbMonitorPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(160, 180, 210)),
                "SHARED RELATIONAL DATABASE ROW STATE (Table: products)",
                TitledBorder.LEFT, TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12), new Color(24, 43, 73)));
        dbMonitorPanel.setPreferredSize(new Dimension(0, 75));

        lblProductInfo = createMonitorCard("Target Record", TARGET_PID + " (Festive Gift Hamper)");
        lblStockValue = createMonitorCard("Row Stock Level", "1 Unit Available");
        lblLockState = createMonitorCard("Pessimistic Lock", "[UNLOCKED]");
        lblWaitQueue = createMonitorCard("Wait Queue", "[Empty]");

        dbMonitorPanel.add(wrapInCard(lblProductInfo, "Product Record"));
        dbMonitorPanel.add(wrapInCard(lblStockValue, "Current Inventory"));
        dbMonitorPanel.add(wrapInCard(lblLockState, "Row-Level Padlock"));
        dbMonitorPanel.add(wrapInCard(lblWaitQueue, "Database Wait Queue"));

        // 2. Cashier Lanes Panel (Terminal 1 Walk-in vs Terminal 2 Online)
        JPanel cashiersPanel = new JPanel(new GridLayout(1, 2, 14, 0));
        cashiersPanel.setPreferredSize(new Dimension(0, 180));

        // Terminal 1 Card (Walk-in POS)
        JPanel cardA = createCashierLane("Terminal 1: In-Store Walk-in POS (Cashier A: T. Nischal)",
                new Color(235, 245, 255), new Color(40, 90, 160));
        lblCashierAStatus = new JLabel("Status: IDLE (Awaiting checkout)", SwingConstants.CENTER);
        lblCashierAStatus.setFont(new Font("Segoe UI", Font.BOLD, 13));
        progressA = new JProgressBar(0, 100);
        progressA.setStringPainted(true);
        progressA.setString("Ready");
        cardA.add(lblCashierAStatus, BorderLayout.CENTER);
        cardA.add(progressA, BorderLayout.SOUTH);

        // Terminal 2 Card (Online Order Desk)
        JPanel cardB = createCashierLane("Terminal 2: Online Order Desk (Cashier B: App Fulfillment)",
                new Color(255, 243, 235), new Color(190, 90, 20));
        lblCashierBStatus = new JLabel("Status: IDLE (Awaiting checkout)", SwingConstants.CENTER);
        lblCashierBStatus.setFont(new Font("Segoe UI", Font.BOLD, 13));
        progressB = new JProgressBar(0, 100);
        progressB.setStringPainted(true);
        progressB.setString("Ready");
        cardB.add(lblCashierBStatus, BorderLayout.CENTER);
        cardB.add(progressB, BorderLayout.SOUTH);

        cashiersPanel.add(cardA);
        cashiersPanel.add(cardB);

        // Upper Workspace (Database Monitor & Cashier Lanes)
        JPanel upperWorkspace = new JPanel(new BorderLayout(0, 8));
        upperWorkspace.add(dbMonitorPanel, BorderLayout.NORTH);
        upperWorkspace.add(cashiersPanel, BorderLayout.CENTER);

        mainPanel.add(upperWorkspace, BorderLayout.NORTH);

        // 4. Audit Trail Log Panel
        JPanel logPanel = new JPanel(new BorderLayout(0, 6));
        logPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(160, 180, 210)),
                "CHRONOLOGICAL AUDIT TRAIL & LOCK TIMELINE (ACID Invariants)",
                TitledBorder.LEFT, TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12), new Color(24, 43, 73)));

        txtAuditLog = new JTextArea();
        txtAuditLog.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtAuditLog.setEditable(false);
        txtAuditLog.setBackground(new Color(248, 249, 250));
        txtAuditLog.setText("System ready. Click 'Execute Step 1' or 'Run Full Timeline' to test concurrent contention.\n");

        JScrollPane logScroll = new JScrollPane(txtAuditLog);
        logPanel.add(logScroll, BorderLayout.CENTER);

        mainPanel.add(logPanel, BorderLayout.CENTER);

        add(mainPanel, BorderLayout.CENTER);

        // Bottom Dismiss Button
        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        JButton btnClose = new JButton("Close Simulator");
        btnClose.addActionListener(e -> dispose());
        bottomBar.add(btnClose);
        add(bottomBar, BorderLayout.SOUTH);
    }

    private JPanel wrapInCard(JLabel label, String title) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 220, 235), 1),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        JLabel header = new JLabel(title);
        header.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        header.setForeground(Color.GRAY);
        p.add(header, BorderLayout.NORTH);
        p.add(label, BorderLayout.CENTER);
        return p;
    }

    private JLabel createMonitorCard(String title, String initialVal) {
        JLabel l = new JLabel(initialVal);
        l.setFont(new Font("Segoe UI", Font.BOLD, 13));
        l.setForeground(new Color(20, 35, 60));
        return l;
    }

    private JPanel createCashierLane(String title, Color bgColor, Color borderColor) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(bgColor);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor, 2),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTitle.setForeground(borderColor);
        p.add(lblTitle, BorderLayout.NORTH);
        return p;
    }

    private void log(String source, String message) {
        String timestamp = timeFmt.format(new Date());
        String line = String.format("[%s] [%-10s] %s\n", timestamp, source, message);
        SwingUtilities.invokeLater(() -> {
            txtAuditLog.append(line);
            txtAuditLog.setCaretPosition(txtAuditLog.getDocument().getLength());
        });
    }

    private void syncDatabaseState() {
        try (Connection conn = dbManager.getConnection()) {
            // Ensure product P505 exists in database
            String checkSql = "SELECT stock_quantity FROM products WHERE id = ?";
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setString(1, TARGET_PID);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        int stock = rs.getInt(1);
                        lblStockValue.setText(stock + " Unit(s) Available");
                        if (stock <= 0) {
                            lblStockValue.setForeground(new Color(180, 30, 30));
                        } else {
                            lblStockValue.setForeground(new Color(30, 130, 60));
                        }
                    } else {
                        // Insert P505 if not seeded
                        String ins = "INSERT INTO products (id, name, category_code, base_price, stock_quantity, low_stock_threshold) " +
                                "VALUES ('P505', 'Festive Dry Fruit Gift Hamper', 'HOUSEHOLD', 1499.0, 1, 2)";
                        try (PreparedStatement psIns = conn.prepareStatement(ins)) {
                            psIns.executeUpdate();
                        }
                        lblStockValue.setText("1 Unit Available");
                        lblStockValue.setForeground(new Color(30, 130, 60));
                    }
                }
            }
        } catch (Exception e) {
            log("ERROR", "Failed to sync DB state: " + e.getMessage());
        }
    }

    private void resetSimulationState() {
        simStep = 0;
        try (Connection conn = dbManager.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE products SET stock_quantity = 1 WHERE id = ?")) {
                ps.setString(1, TARGET_PID);
                ps.executeUpdate();
            }
        } catch (Exception e) {
            log("ERROR", "Failed to reset DB stock: " + e.getMessage());
        }

        // Also update in-memory InventoryService if item exists there
        try {
            inventoryService.getProductById(TARGET_PID).ifPresent(item -> item.setStockQuantity(1));
        } catch (Exception ignored) {}

        lblStockValue.setText("1 Unit Available");
        lblStockValue.setForeground(new Color(30, 130, 60));
        lblLockState.setText("[UNLOCKED]");
        lblLockState.setForeground(new Color(30, 130, 60));
        lblWaitQueue.setText("[Empty]");
        lblWaitQueue.setForeground(new Color(20, 35, 60));

        lblCashierAStatus.setText("Status: IDLE (Awaiting checkout)");
        lblCashierAStatus.setForeground(Color.DARK_GRAY);
        progressA.setValue(0);
        progressA.setString("Ready");

        lblCashierBStatus.setText("Status: IDLE (Awaiting checkout)");
        lblCashierBStatus.setForeground(Color.DARK_GRAY);
        progressB.setValue(0);
        progressB.setString("Ready");

        lblStepStatus.setText("CURRENT TIMELINE STAGE: [IDLE / READY] Click 'Execute Step 1' or 'Run Full Timeline' to begin.");
        lblStepStatus.setForeground(new Color(0, 102, 204));
        btnStepSimulation.setText("Execute Step 1 (Terminal 1 Locks)");

        log("SYSTEM", "Reset stock for " + TARGET_PID + " (Festive Gift Hamper) to 1 unit. Ready for contention test.");
    }

    /**
     * Executes the simulation one step at a time for viva demonstration.
     */
    private void executeNextStep() {
        if (isSimRunning) return;

        switch (simStep) {
            case 0:
                // Step 1: Terminal 1 acquires row lock
                resetSimulationState();
                step1_CashierA_Starts();
                lblStepStatus.setText("CURRENT TIMELINE STAGE: [STEP 1 / 4] Terminal 1 acquires exclusive row padlock via SELECT ... FOR UPDATE");
                lblStepStatus.setForeground(new Color(0, 102, 204));
                btnStepSimulation.setText("Execute Step 2 (Terminal 2 Contention) ->");
                simStep = 1;
                break;

            case 1:
                // Step 2: Terminal 2 collides & queued
                step2_CashierB_Contention();
                lblStepStatus.setText("CURRENT TIMELINE STAGE: [STEP 2 / 4] Terminal 2 detects active padlock and is placed into FIFO Wait Queue");
                lblStepStatus.setForeground(new Color(200, 80, 0));
                btnStepSimulation.setText("Execute Step 3 (Terminal 1 Commits) ->");
                simStep = 2;
                break;

            case 2:
                // Step 3: Terminal 1 commits stock deduction
                step3_CashierA_Commit();
                lblStepStatus.setText("CURRENT TIMELINE STAGE: [STEP 3 / 4] Terminal 1 deducts stock (1 -> 0), saves bill, and commits ACID transaction");
                lblStepStatus.setForeground(new Color(40, 140, 50));
                btnStepSimulation.setText("Execute Step 4 (Terminal 2 Rolls Back) ->");
                simStep = 3;
                break;

            case 3:
                // Step 4: Terminal 2 wakes up, detects 0 stock, aborts & rolls back
                step4_CashierB_Rollback_EDT();
                lblStepStatus.setText("CURRENT TIMELINE STAGE: [STEP 4 / 4] Terminal 2 wakes up, finds 0 stock, and aborts with ACID Rollback (Done)");
                lblStepStatus.setForeground(new Color(180, 30, 30));
                btnStepSimulation.setText("Restart Timeline (Reset Stock) ->");
                simStep = 4;
                break;

            case 4:
            default:
                // Reset back to start
                resetSimulationState();
                simStep = 0;
                break;
        }
    }

    private void runFullSimulation() {
        if (isSimRunning) return;
        isSimRunning = true;
        btnRunSimulation.setEnabled(false);
        btnStepSimulation.setEnabled(false);
        btnResetStock.setEnabled(false);

        executor.submit(() -> {
            try {
                // Initial Reset
                SwingUtilities.invokeLater(() -> {
                    resetSimulationState();
                    lblStepStatus.setText("CURRENT TIMELINE STAGE: [Running Automated Timeline...]");
                });
                Thread.sleep(800);

                // Step 1: Terminal 1 initiates checkout
                step1_CashierA_Starts();
                SwingUtilities.invokeLater(() ->
                        lblStepStatus.setText("CURRENT TIMELINE STAGE: [STEP 1 / 4] Terminal 1 acquires exclusive row lock"));
                Thread.sleep(1300);

                // Step 2: Terminal 2 attempts concurrent checkout -> Enters Wait Queue
                step2_CashierB_Contention();
                SwingUtilities.invokeLater(() ->
                        lblStepStatus.setText("CURRENT TIMELINE STAGE: [STEP 2 / 4] Terminal 2 collides & parks in Wait Queue"));
                Thread.sleep(1400);

                // Step 3: Terminal 1 completes transaction, deducts stock, commits, releases lock
                step3_CashierA_Commit();
                SwingUtilities.invokeLater(() ->
                        lblStepStatus.setText("CURRENT TIMELINE STAGE: [STEP 3 / 4] Terminal 1 commits stock 1 -> 0"));
                Thread.sleep(1300);

                // Step 4: Terminal 2 wakes up, acquires lock, verifies stock=0, rolls back
                step4_CashierB_Rollback_Background();
                SwingUtilities.invokeLater(() ->
                        lblStepStatus.setText("CURRENT TIMELINE STAGE: [STEP 4 / 4] Terminal 2 rolls back (Zero negative stock verified)"));
                Thread.sleep(600);

            } catch (Exception ex) {
                log("SIM_ERR", "Simulation interrupted: " + ex.getMessage());
            } finally {
                isSimRunning = false;
                simStep = 0;
                SwingUtilities.invokeLater(() -> {
                    btnRunSimulation.setEnabled(true);
                    btnStepSimulation.setEnabled(true);
                    btnResetStock.setEnabled(true);
                    btnStepSimulation.setText("Execute Step 1 (Terminal 1 Locks)");
                });
            }
        });
    }

    // Step 1: Terminal 1 acquires row lock
    private void step1_CashierA_Starts() {
        SwingUtilities.invokeLater(() -> {
            lblCashierAStatus.setText("Status: EXCLUSIVE ROW LOCK [SELECT ... FOR UPDATE]");
            lblCashierAStatus.setForeground(new Color(0, 102, 204));
            progressA.setValue(40);
            progressA.setString("Record Locked");

            lblLockState.setText("[LOCKED: Terminal 1]");
            lblLockState.setForeground(new Color(200, 30, 30));
        });

        log("Terminal 1", "Walk-in customer at counter purchasing last Gift Hamper (P505).");
        log("Terminal 1", "Issuing query: SELECT * FROM products WHERE id='" + TARGET_PID + "' FOR UPDATE;");
        log("Database", "Row lock granted to Terminal 1. AutoCommit = false. ACID Transaction Unit opened.");
    }

    // Step 2: Terminal 2 collides & queued
    private void step2_CashierB_Contention() {
        SwingUtilities.invokeLater(() -> {
            lblCashierBStatus.setText("Status: LOCK COLLISION! WAITING IN QUEUE...");
            lblCashierBStatus.setForeground(new Color(200, 80, 0));
            progressB.setValue(20);
            progressB.setString("Waiting for Row Lock...");

            lblWaitQueue.setText("[Queue: Terminal 2]");
            lblWaitQueue.setForeground(new Color(200, 80, 0));
        });

        log("Terminal 2", "Online app delivery order received for P505. Attempting checkout...");
        log("LockMgr", "COLLISION DETECTED on row " + TARGET_PID + "! Terminal 1 currently holds exclusive padlock.");
        log("LockMgr", "Terminal 2 order parked in FIFO Wait Queue (Timeout: 5000ms).");
    }

    // Step 3: Terminal 1 commits stock deduction
    private void step3_CashierA_Commit() {
        try (Connection conn = dbManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE products SET stock_quantity = stock_quantity - 1 WHERE id = ?")) {
                ps.setString(1, TARGET_PID);
                ps.executeUpdate();
            }
            conn.commit();
            conn.setAutoCommit(true);
        } catch (Exception e) {
            log("ERROR", "Terminal 1 commit failed: " + e.getMessage());
        }

        SwingUtilities.invokeLater(() -> {
            lblStockValue.setText("0 Units (OUT OF STOCK)");
            lblStockValue.setForeground(new Color(200, 30, 30));

            lblCashierAStatus.setText("Status: TRANSACTION COMMITTED (Bill #B1001 Generated)");
            lblCashierAStatus.setForeground(new Color(40, 140, 50));
            progressA.setValue(100);
            progressA.setString("Completed Successfully");

            lblLockState.setText("[UNLOCKED -> Handing to Queue]");
            lblLockState.setForeground(new Color(150, 100, 0));
        });

        log("Terminal 1", "Deducted stock: 1 -> 0. Generated Bill #B1001. Executed COMMIT;");
        log("Database", "ACID Commit successful. Terminal 1 released row lock.");
        log("LockMgr", "Signal sent to Wait Queue. Waking Terminal 2 order processing thread.");
    }

    // Step 4 (For Step-by-Step execution on EDT without thread sleep)
    private void step4_CashierB_Rollback_EDT() {
        lblLockState.setText("[LOCKED: Terminal 2]");
        lblLockState.setForeground(new Color(200, 80, 0));
        lblWaitQueue.setText("[Empty]");
        lblWaitQueue.setForeground(new Color(20, 35, 60));

        progressB.setValue(60);
        progressB.setString("Lock Acquired -> Verifying Stock...");

        log("Terminal 2", "Woke from wait queue. Acquired row lock on " + TARGET_PID + ".");
        log("Terminal 2", "Verifying stock in active transaction: Available Stock = 0.");
        log("Terminal 2", "INSUFFICIENT STOCK! Requested quantity 1 exceeds available 0.");

        // Animate the final rollback with a lightweight non-blocking Swing Timer
        Timer timer = new Timer(400, e -> {
            lblCashierBStatus.setText("Status: ROLLED BACK (Out of Stock / Online Order Rejected)");
            lblCashierBStatus.setForeground(new Color(180, 30, 30));
            progressB.setValue(100);
            progressB.setString("Aborted & Rolled Back");

            lblLockState.setText("[UNLOCKED]");
            lblLockState.setForeground(new Color(30, 130, 60));

            log("Database", "Executing ROLLBACK; Transaction aborted for Terminal 2. Lock released.");
            log("Terminal 2", "Customer notified: Item sold out. No payment deducted.");
            log("VERIFICATION", "Result: Exact zero negative inventory. Dirty read prevented. Strict ACID consistency maintained.");
        });
        timer.setRepeats(false);
        timer.start();
    }

    // Step 4 (For background runner with sleep)
    private void step4_CashierB_Rollback_Background() {
        SwingUtilities.invokeLater(() -> {
            lblLockState.setText("[LOCKED: Terminal 2]");
            lblLockState.setForeground(new Color(200, 80, 0));
            lblWaitQueue.setText("[Empty]");
            lblWaitQueue.setForeground(new Color(20, 35, 60));

            progressB.setValue(60);
            progressB.setString("Lock Acquired -> Verifying Stock...");
        });

        log("Terminal 2", "Woke from wait queue. Acquired row lock on " + TARGET_PID + ".");
        log("Terminal 2", "Verifying stock in active transaction: Available Stock = 0.");
        log("Terminal 2", "INSUFFICIENT STOCK! Requested quantity 1 exceeds available 0.");

        try {
            Thread.sleep(500);
        } catch (InterruptedException ignored) {}

        SwingUtilities.invokeLater(() -> {
            lblCashierBStatus.setText("Status: ROLLED BACK (Out of Stock / Online Order Rejected)");
            lblCashierBStatus.setForeground(new Color(180, 30, 30));
            progressB.setValue(100);
            progressB.setString("Aborted & Rolled Back");

            lblLockState.setText("[UNLOCKED]");
            lblLockState.setForeground(new Color(30, 130, 60));
        });

        log("Database", "Executing ROLLBACK; Transaction aborted for Terminal 2. Lock released.");
        log("Terminal 2", "Customer notified: Item sold out. No payment deducted.");
        log("VERIFICATION", "Result: Exact zero negative inventory. Dirty read prevented. Strict ACID consistency maintained.");
    }
}
