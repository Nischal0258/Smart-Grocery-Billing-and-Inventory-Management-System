# Feature Implementation Plan

## Project: Smart Grocery Billing and Inventory Management System

---

## Feature 1: Real-Time Stock Empty Alert System

### Objective
Display immediate pop-up alerts to **both cashier (POS) and admin (Inventory/Reports tabs)** whenever any product's stock reaches **zero (0)** after a sale/checkout.

### Current State Analysis
- `AlertService` only provides `filterLowStock()` which checks `stock <= threshold` — no zero-stock specific logic
- `InventoryService.deductStock()` reduces stock but doesn't trigger any notification
- `POSPanel.handleCheckout()` completes sales but doesn't check for zero-stock post-sale
- No cross-tab notification mechanism exists (POS tab → Inventory tab → Reports tab)

### Implementation Plan

#### 1.1 Extend AlertService (`src/com/grocery/service/AlertService.java`)
```java
// New methods to add:
public List<Product> filterOutOfStock(List<Product> products)  // stock == 0
public List<Product> filterJustDepleted(List<Product> before, List<Product> after)  // compare snapshots
```

#### 1.2 Add Alert Event System (Observer Pattern)
Create `StockAlertListener` interface and `StockAlertEvent` class:
```java
// New file: src/com/grocery/service/StockAlertListener.java
public interface StockAlertListener {
    void onStockDepleted(StockAlertEvent event);
    void onStockLow(StockAlertEvent event);
}

// New file: src/com/grocery/service/StockAlertEvent.java
public class StockAlertEvent {
    private final Product product;
    private final int previousStock;
    private final int currentStock;
    private final AlertType type; // OUT_OF_STOCK, LOW_STOCK
    private final LocalDateTime timestamp;
}
```

#### 1.3 Modify InventoryService (`src/com/grocery/service/InventoryService.java`)
- Add `List<StockAlertListener> alertListeners` field
- Add `addStockAlertListener(StockAlertListener listener)` method
- In `deductStock()`: capture stock before/after, fire `StockAlertEvent` if stock reaches 0
- In `restock()`: fire event if stock was 0 and now > 0 (optional "restocked" notification)

#### 1.4 Update POSPanel (`src/com/grocery/ui/POSPanel.java`)
- Implement `StockAlertListener`
- Register with `InventoryService` in constructor
- In `onStockDepleted()`: show `JOptionPane.showMessageDialog()` with **ERROR** icon, product name, ID
- Also update scanner status label (already exists) with red alert text
- Play system beep (`Toolkit.getDefaultToolkit().beep()`)

#### 1.5 Update InventoryPanel (`src/com/grocery/ui/InventoryPanel.java`)
- Implement `StockAlertListener`
- Register with `InventoryService`
- In `onStockDepleted()`: show pop-up alert **AND** auto-refresh table, scroll to affected row
- Highlight row in table with stronger red (already has renderer for low stock)

#### 1.6 Update MainDashboardFrame (`src/com/grocery/ui/MainDashboardFrame.java`)
- Implement `StockAlertListener` at frame level
- Register all panels (POS, Inventory, Reports) as listeners
- Centralized alert routing ensures **all open tabs receive notification** regardless of active tab

#### 1.7 Visual Alert Design
| Alert Type | Icon | Color | Sound | Auto-dismiss |
|------------|------|-------|-------|--------------|
| Out of Stock | ERROR | Red (#C62828) | Beep | No (requires OK) |
| Low Stock | WARNING | Orange (#EF6C00) | None | Yes (3 sec toast) |

---

## Feature 2: Report Export / Download Functionality

### Objective
Add **"Export Report"** buttons to the Reports Panel allowing admins to download **Daily, Weekly, and Monthly** reports as **CSV** and **PDF** files for offline analysis.

### Current State Analysis
- `ReportsPanel` has three tabs: Daily, Weekly, Monthly
- Each tab has KPI cards + data tables (`JTable` with `DefaultTableModel`)
- `ReportService` returns summary objects (`DailySummary`, `WeeklySummary`, `MonthlySummary`) with all data
- No export functionality exists currently
- `ReceiptFormatter` exists for receipt text formatting — can be adapted

### Implementation Plan

#### 2.1 Create Export Service (`src/com/grocery/service/ExportService.java`)
New service class handling all export formats:
```java
public class ExportService {
    // CSV Exports
    public File exportDailyToCsv(ReportService.DailySummary summary, File targetDir)
    public File exportWeeklyToCsv(ReportService.WeeklySummary summary, File targetDir)
    public File exportMonthlyToCsv(ReportService.MonthlySummary summary, File targetDir)
    
    // PDF Exports (using iText or built-in Java print-to-PDF)
    public File exportDailyToPdf(ReportService.DailySummary summary, File targetDir)
    public File exportWeeklyToPdf(ReportService.WeeklySummary summary, File targetDir)
    public File exportMonthlyToPdf(ReportService.MonthlySummary summary, File targetDir)
    
    // Generic table export
    public File exportTableToCsv(JTable table, String filename, File targetDir)
}
```

**Dependencies**: Add `itextpdf` JAR to `lib/` for PDF generation, or use `java.awt.print.PrinterJob` with `PrintServiceLookup` for "Microsoft Print to PDF" (no extra deps).

#### 2.2 Update ReportsPanel (`src/com/grocery/ui/ReportsPanel.java`)

**For each tab (Daily, Weekly, Monthly):**
- Add export button group in top toolbar:
  ```java
  JButton exportCsvBtn = new JButton("Export CSV");
  JButton exportPdfBtn = new JButton("Export PDF");
  JButton exportTableCsvBtn = new JButton("Export Table CSV");
  ```
- Button actions call `ExportService` via `SwingWorker` (non-blocking)
- Show `JFileChooser` for save location (default: `reports/` folder)
- Show success dialog with file path + "Open Folder" button

**File naming convention:**
- `Daily_Report_YYYY-MM-DD.csv`
- `Weekly_Report_YYYY-MM-DD_to_YYYY-MM-DD.csv`
- `Monthly_Report_YYYY-MM.csv`

#### 2.3 Add Report Directory Structure
- Create `reports/` folder at project root (like `receipts/`)
- `ExportService` ensures directory exists

#### 2.4 CSV Format Specification
**Daily CSV:**
```
Report Type,Daily Sales Summary
Date,2026-10-24
Gross Revenue (₹),12500.50
GST Collected (₹),1850.00
Discounts Given (₹),450.00
Transactions,42
Average Order Value (₹),297.63
Top Selling Item,P101 (15 units)

--- Transactions ---
Invoice #,Timestamp,Cashier,Items Sold,Subtotal,Tax,Discount,Total,Tender,Ref
INV001,2026-10-24 10:15:30,cashier1,"P101x2;P201x1",500.00,90.00,0.00,590.00,CASH,TXN001
```

**Weekly CSV:** Similar with 7-day trend table
**Monthly CSV:** Similar with top 5 items + payment distribution tables

#### 2.5 PDF Format Specification
- Professional letterhead: "SMART GROCERY SUPERMART"
- Report title, date range, generated timestamp
- KPI summary cards as formatted table
- Data tables with borders, alternating row colors
- Footer: page numbers, generated by user

---

## Integration Points

### Shared Components
1. **ExportService** used by ReportsPanel only (admin feature)
2. **StockAlertListener** used by POSPanel, InventoryPanel, MainDashboardFrame (both cashier + admin)

### Data Flow

**Stock Alert Flow:**
```
Checkout (POSPanel) 
  → BillingService.checkout() 
  → InventoryService.deductStock() 
  → StockAlertEvent fired 
  → MainDashboardFrame routes to all listeners 
  → POSPanel.showAlert() + InventoryPanel.showAlert() + ReportsPanel.showAlert()
```

**Report Export Flow:**
```
User clicks "Export CSV" on ReportsPanel
  → SwingWorker calls ExportService.exportXxxToCsv()
  → JFileChooser shown
  → File written to disk
  → Success dialog with "Open Folder" action
```

---

## File Changes Summary

### New Files (5)
| File | Purpose |
|------|---------|
| `src/com/grocery/service/StockAlertListener.java` | Observer interface |
| `src/com/grocery/service/StockAlertEvent.java` | Event payload |
| `src/com/grocery/service/ExportService.java` | CSV/PDF export logic |
| `lib/itextpdf-5.5.13.3.jar` (or similar) | PDF generation dependency |
| `reports/` (directory) | Default export folder |

### Modified Files (6)
| File | Changes |
|------|---------|
| `src/com/grocery/service/AlertService.java` | Add `filterOutOfStock()`, `filterJustDepleted()` |
| `src/com/grocery/service/InventoryService.java` | Add listener registry, fire events in `deductStock()`/`restock()` |
| `src/com/grocery/ui/POSPanel.java` | Implement `StockAlertListener`, show pop-up alerts |
| `src/com/grocery/ui/InventoryPanel.java` | Implement `StockAlertListener`, auto-refresh + highlight |
| `src/com/grocery/ui/MainDashboardFrame.java` | Central listener registry, route alerts to all panels |
| `src/com/grocery/ui/ReportsPanel.java` | Add export buttons, wire to `ExportService` |

### Build Script Updates
- `build.bat` / `run.bat`: Add itextpdf JAR to classpath if using iText

---

## Testing Checklist

### Feature 1: Stock Empty Alerts
- [ ] Sell last unit of a product via POS → Cashier sees red pop-up immediately
- [ ] Switch to Inventory tab → Admin sees same pop-up + table highlights row
- [ ] Switch to Reports tab → Admin sees pop-up
- [ ] Restock product → Optional "Restocked" notification (green toast)
- [ ] Multiple products go to 0 in single checkout → One consolidated alert or sequential
- [ ] Alert persists until dismissed (not auto-dismiss)

### Feature 2: Report Export
- [ ] Daily tab → Export CSV → File opens in Excel correctly
- [ ] Daily tab → Export PDF → File opens in PDF viewer, formatted
- [ ] Weekly tab → Export CSV/PDF → Date range correct in filename/content
- [ ] Monthly tab → Export CSV/PDF → Top 5 items + payment breakdown included
- [ ] "Export Table CSV" exports only visible table data (filtered view)
- [ ] Default save location: `reports/` folder
- [ ] "Open Folder" button opens Windows Explorer at file location

---

## Estimated Effort

| Task | Complexity | Est. Lines |
|------|------------|------------|
| StockAlertListener/Event classes | Low | ~80 |
| AlertService extensions | Low | ~30 |
| InventoryService listener integration | Medium | ~50 |
| POSPanel alert UI | Low | ~40 |
| InventoryPanel alert UI | Low | ~30 |
| MainDashboardFrame routing | Low | ~30 |
| ExportService (CSV) | Medium | ~150 |
| ExportService (PDF) | Medium | ~200 |
| ReportsPanel export buttons | Medium | ~100 |
| **Total** | | **~710 lines** |

---

## Priority Order (Recommended)
1. **StockAlertListener + StockAlertEvent** (foundation)
2. **InventoryService integration** (event firing)
3. **MainDashboardFrame routing** (central hub)
4. **POSPanel + InventoryPanel alert UI** (user-facing)
5. **ExportService CSV** (core export)
6. **ReportsPanel CSV buttons** (user-facing)
7. **ExportService PDF** (enhancement)
8. **ReportsPanel PDF buttons** (enhancement)

---

## Notes & Considerations

1. **Thread Safety**: All Swing UI updates from `StockAlertListener` must use `SwingUtilities.invokeLater()`
2. **Duplicate Alerts**: Dedupe by product ID within 5-second window to avoid spam
3. **PDF Library**: If avoiding new JARs, use `PrinterJob` + "Microsoft Print to PDF" (Windows built-in) — simpler, zero deps
4. **Permissions**: Export only for MANAGER role (already gated by tab visibility)
5. **Internationalization**: Keep alert messages in resource bundle for future i18n
6. **Configuration**: Add `config/alerts.properties` for threshold customization (future)

---

## Approval Required

Please review and confirm:
1. ✅ Alert design (modal dialog vs toast vs both)
2. ✅ Export formats (CSV mandatory, PDF optional?)
3. ✅ PDF approach (iText JAR vs system Print-to-PDF)
4. ✅ Alert deduplication window (5 sec OK?)
5. ✅ Default export folder name (`reports/`)

Once approved, I'll start implementation in the priority order above.