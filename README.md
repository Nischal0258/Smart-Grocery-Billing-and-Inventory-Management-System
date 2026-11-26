# Smart Grocery Billing and Inventory Management System

**Project-Based Learning (PBL) Submission**  
**Course**: II B.Tech I Sem CSE PBL  
**Institution**: Geethanjali College of Engineering and Technology (UGC Autonomous)  
**Lead Student**: T. Nischal (Roll No: `25R11A05C4`)  
**Email**: `25r11a05c4@gcet.edu.in` | **Contact**: `910930986`  

---

## 📌 Abstract

Retail grocery management frequently suffers from critical operational bottlenecks that degrade customer experience and lower profit margins: slow checkout processes, manual calculation errors in pricing, quantity totals, discounts, and taxes, inaccurate inventory tracking leading to unrecorded stock depletion or expired goods, and lack of real-time sales auditing for store managers.

The **Smart Grocery Billing and Inventory Management System** is a desktop application engineered in Java using Object-Oriented Programming (OOP) principles. It combines a fast Point-of-Sale (POS) checkout interface with automated real-time inventory management, low-inventory alerts, dynamic discount engines, multi-horizon sales reporting, and itemized receipt generation (on-screen preview, system print, and text file export).

---

## 🚀 Key Features

1. **Fast POS Billing Counter**:
   - Live product search by ID, name, or category.
   - Quantity spinners and instant stock availability validation.
   - Dynamic real-time cart table showing base rate, quantity, tax amount, discount, and line total.
   - Grand Total card displaying subtotal, statutory GST taxes, discounts, and payable total.

2. **Real-Time Synchronous Inventory Management**:
   - Stock automatically decrements upon successful checkout.
   - Prevention of overselling via `InsufficientStockException`.
   - Visual alerts with soft-red highlighting for low-stock and near-expiry items.
   - Full Product CRUD (Add new product, edit, restock, delete) with manager clearance.

3. **6 Product Department Subclasses (Inheritance & Polymorphism)**:
   - `PerishableProduct` (Dairy, Fruits, Bakery — 5% GST, expiry date tracking).
   - `PackagedFoodProduct` (Snacks, Staples, Flour — 12% GST, net weight tracking).
   - `BeverageProduct` (Cold drinks, Juices, Mineral water — 12% to 18% GST, volume and carbonation flags).
   - `HouseholdProduct` (Cleaners, Detergents — 18% GST, hazardous safety warnings).
   - `PersonalCareProduct` (Soaps, Shampoos, Oral care — 18% GST, brand tracking).
   - `WeighedProduceProduct` (Loose vegetables, fruits — price per kg, tare weight subtraction, 0% or 5% GST). (Matching PPT Slide 4: Packaged Goods vs Weighed Produce).

4. **Modernized FlatLaf UI**:
   - Enhanced Java Swing desktop interface using FlatLaf styling (matching PPT Slide 6 & 9) with rounded corners, modern table row height, and card styling.

5. **Dynamic Discount Engine (Strategy Pattern)**:
   - `Standard / No Discount` (Regular pricing).
   - `Bulk Saver` (10% off automatically when purchasing $\ge 5$ units).
   - `Seasonal Promo` (15% festive promotion).
   - `Club Member Privileges` (5% discount for store loyalty club members).
   - `Category Promo` (15% off specifically on targeted categories like Household).
   - `Big Basket Bonanza` (Tiered order discount: instant flat ₹100 off on carts $\ge ₹1,000$).

5. **Multi-Channel Tender Processing (Interface Abstraction)**:
   - Contract interface: `Payable`.
   - `CashPayment`: Real-time change due calculation based on tendered cash.
   - `UPIPayment`: Instant VPA verification and mock digital reference generation.
   - `CardPayment`: Masked card authorization with last 4-digit reference.

6. **Receipt Generation**:
   - On-screen formatted invoice preview.
   - Physical printer integration via `java.awt.print.PrinterJob`.
   - Automatic and manual export to `.txt` files in `receipts/` directory.

7. **Multi-Horizon Sales Reporting**:
   - **Daily Sales Summary**: Gross revenue, GST collected, discounts given, order count, AOV, top-moving item, and transaction table.
   - **Weekly Aggregation**: 7-day rolling performance table with day-by-day revenue trends.
   - **Monthly Performance**: Month-to-date revenue, top 5 fast-moving items, and tender channel distribution.

8. **Managerial User Account Administration**:
   - Role-based security (`MANAGER` vs `CASHIER`).
   - Managers can view, create, and delete cashier and manager accounts stored in `data/users.csv`.
   - Protected against accidental self-deletion of active manager session.

---

## 🏛️ OOP Concepts Matrix

| OOP Pillar | Where Applied | Benefit |
| :--- | :--- | :--- |
| **Encapsulation** | `Product.java`, `BillItem.java`, `User.java` | Protects stock levels and pricing from illegal negative values. Mutators validate domain rules. |
| **Inheritance** | Base `Product` extended by 5 category subclasses | Reuses common product logic while specializing expiry, net weight, volume, and hazard flags. |
| **Polymorphism** | `product.getTaxRate()`, `DiscountPolicy` hierarchy | Dynamic runtime dispatch for category tax rates and discount algorithms with zero `if-else` cascades. |
| **Abstraction / Interfaces** | `Payable` interface (`Cash`, `UPI`, `Card`) | Decouples the POS checkout engine from specific payment gateways. |

*See [`docs/OOP_MAPPING.md`](docs/OOP_MAPPING.md) for the detailed viva and exam preparation guide.*

---

## 📂 Project Structure

```
c:\Users\Dell\Desktop\PBL\
├── src/
│   └── com/
│       └── grocery/
│           ├── Main.java                          # Main GUI Desktop Entry Point
│           ├── TestRunner.java                    # Automated Headless Test Suite (41 Tests)
│           ├── model/                             # Domain Models & Exceptions
│           │   ├── Product.java                   # Abstract Base Product
│           │   ├── PerishableProduct.java         # Subclass: Dairy, Bakery
│           │   ├── PackagedFoodProduct.java       # Subclass: Snacks, Staples
│           │   ├── BeverageProduct.java           # Subclass: Cold Drinks, Juices
│           │   ├── HouseholdProduct.java          # Subclass: Cleaning, Detergents
│           │   ├── PersonalCareProduct.java       # Subclass: Toiletries, Soaps
│           │   ├── WeighedProduceProduct.java     # Subclass: Loose Produce by Weight (Tare & Origin)
│           │   ├── BillItem.java                  # Cart Line Item
│           │   ├── Bill.java                      # Full Transaction Aggregate
│           │   ├── SalesRecord.java               # Historical Audit Record
│           │   ├── User.java                      # System Credentials & Role
│           │   ├── UserRole.java                  # Role Enum (MANAGER, CASHIER)
│           │   └── InsufficientStockException.java# Checked Exception
│           ├── database/                          # Relational 3NF & ACID Locking
│           │   ├── DatabaseManager.java           # Embedded H2 3NF Relational Tables & Transactions
│           │   └── PessimisticLockManager.java    # SELECT ... FOR UPDATE & Wait Queue
│           ├── hardware/                          # Retail Peripheral Integration
│           │   ├── BarcodeScannerHandler.java     # UPOS/JavaPOS Keystroke Wedge & Simulation
│           │   └── EscPosEncoder.java             # ESC/POS Thermal Printer Binary Byte Protocol
│           ├── discount/                          # Polymorphic Discount Strategies
│           │   ├── DiscountPolicy.java            # Abstract Strategy Base
│           │   ├── NoDiscount.java
│           │   ├── BulkDiscount.java
│           │   ├── SeasonalDiscount.java
│           │   ├── MemberLoyaltyDiscount.java
│           │   ├── CategoryDiscount.java
│           │   └── TieredOrderDiscount.java
│           ├── payment/                           # Interface & Payment Implementations
│           │   ├── Payable.java                   # Settlement Contract Interface
│           │   ├── CashPayment.java
│           │   ├── UPIPayment.java
│           │   └── CardPayment.java
│           ├── dao/                               # Persistence Layer
│           │   ├── ProductDAO.java
│           │   ├── SalesDAO.java
│           │   └── UserDAO.java
│           ├── service/                           # Business Logic Layer
│           │   ├── InventoryService.java
│           │   ├── BillingService.java
│           │   ├── AuthService.java
│           │   ├── ReportService.java
│           │   └── AlertService.java
│           ├── ui/                                # Java Swing Desktop GUI (FlatLaf)
│           │   ├── LoginFrame.java
│           │   ├── MainDashboardFrame.java
│           │   ├── POSPanel.java                  # POS with UPOS Barcode Scanner
│           │   ├── InventoryPanel.java
│           │   ├── ReportsPanel.java              # SwingWorker Non-Blocking Reports
│           │   ├── UserManagementPanel.java
│           │   ├── ReceiptDialog.java             # 80mm Thermal Emulation & Hex Dump
│           │   └── ConcurrencySimulatorDialog.java# Slide 7 Lock Timeline Simulator
│           └── util/                              # Formatting & Date Utilities
│               ├── ReceiptFormatter.java
│               └── DateHelper.java
├── lib/                                           # Runtime Libraries
│   ├── flatlaf.jar                                # FlatLaf Modern Look & Feel (v3.6)
│   └── h2.jar                                     # H2 3NF Relational Database (v2.3)
├── data/                                          # CSV & Database Storage
│   ├── grocery_db.mv.db                           # H2 Embedded Relational DB
│   ├── products.csv
│   ├── users.csv
│   └── sales_log.csv
├── receipts/                                      # Saved Invoices (.txt and .bin)
├── docs/
│   └── OOP_MAPPING.md                             # Academic Viva & Code Mapping Guide
├── build.bat                                      # Compilation Script
├── run.bat                                        # Desktop Application Launcher
└── README.md
```

---

## 🔑 Default Login Credentials

| Role | Username | Password | Access Privileges |
| :--- | :--- | :--- | :--- |
| **Store Manager** | `admin` | `admin123` | Full Access: POS, Inventory CRUD, Restock, Sales Reports, Staff Management |
| **Cashier 1** | `cashier1` | `pass123` | POS Billing Counter, Barcode Scanning, Catalog View |
| **Cashier 2** | `cashier2` | `cashier123` | POS Billing Counter, Barcode Scanning, Catalog View |

---

## 💻 How to Compile and Run

### Option 1: Double-Click Launcher (Windows)
- Double click `run.bat` (automatically compiles if binaries are missing and launches the GUI).
- Or run `build.bat` to compile manually.

### Option 2: Terminal / Command Line
```powershell
# 1. Compile all Java source files into bin/
cmd.exe /c "dir /s /b src\*.java > sources.txt && javac -encoding UTF-8 -cp "lib/flatlaf.jar;lib/h2.jar;lib/*" -d bin @sources.txt && del sources.txt"

# 2. Run the Main Desktop Application
java -cp "bin;lib/flatlaf.jar;lib/h2.jar;lib/*" com.grocery.Main

# 3. (Optional) Run the 70-case Automated Verification Test Suite
java -cp "bin;lib/flatlaf.jar;lib/h2.jar;lib/*" com.grocery.TestRunner
```

---

## 📊 Verification & Test Results
The automated test suite (`TestRunner.java`) validates **70 distinct test assertions** across 12 core modules:
1. Encapsulation & Negative Stock Prevention
2. Inheritance & Polymorphic Tax Rates (0%, 5%, 12%, 18%) & Weighed Produce (Tare & Origin)
3. Discount Policies (No Discount, Bulk, Seasonal, Loyalty, Category, Tiered)
4. Payment Abstraction (`Cash`, `UPI`, `Card`)
5. Billing & Synchronous Stock Deduction
6. Sales Reporting (Daily, Weekly, Monthly)
7. User Account Creation, Deletion, and Self-Deletion Safeguards
8. 3NF Relational Database Schema & Foreign Key Constraints
9. Pessimistic Row-Level Locking (`SELECT ... FOR UPDATE`), Collision Detection & Wait Queue
10. ACID Transaction Atomicity & Rollback Invariants
11. UniversalPOS / JavaPOS Barcode Scanner Interface & Simulation
12. ESC/POS Thermal Receipt Raw Byte Protocol & Code128 Barcodes

**Result**: `70 / 70 Tests Passed Successfully (100% Pass Rate)`.
