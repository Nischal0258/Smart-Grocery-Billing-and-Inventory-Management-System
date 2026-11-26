# Object-Oriented Programming (OOP) Mapping & Viva Guide

**Project**: Smart Grocery Billing and Inventory Management System  
**Institution**: Geethanjali College of Engineering and Technology  
**Department**: Computer Science and Engineering (II B.Tech I Sem CSE PBL)  
**Lead Student**: T. Nischal (Roll No: `25R11A05C4`)  

---

## 1. Overview of OOP Implementation

This project was built from the ground up to embody core Object-Oriented Programming principles:

```
                  ┌──────────────────────────────────────────────┐
                  │          CORE OOP PILLARS IN GROCERY POS     │
                  └──────────────────────────────────────────────┘
                                         │
       ┌──────────────────┬──────────────┴─────┬──────────────────┐
       ▼                  ▼                    ▼                  ▼
 [ENCAPSULATION]    [INHERITANCE]        [POLYMORPHISM]     [INTERFACES]
  Protected State    Base Product        Dynamic Taxes       Payable Tender
  & Invariants       Hierarchy           & Strategies        Abstraction
```

---

## 2. Principle 1: Encapsulation

### Definition
Encapsulation binds data (attributes) and methods operating on that data into a single unit (class), while hiding internal representations from outside tampering through access modifiers (`private`).

### Application in this Project
In retail grocery systems, stock quantities and pricing must never be arbitrarily modified or set to invalid states (such as negative stock).

- **File**: `src/com/grocery/model/Product.java`
  - All critical fields (`basePrice`, `stockQuantity`, `lowStockThreshold`) are declared `private`.
  - Mutators validate business rules before modifying state:
    ```java
    public void setStockQuantity(int stockQuantity) {
        if (stockQuantity < 0) {
            throw new IllegalArgumentException("Stock quantity cannot be negative.");
        }
        this.stockQuantity = stockQuantity;
    }
    ```
  - Stock mutations occur via synchronized domain operations:
    ```java
    public void deductStock(int qty) throws InsufficientStockException {
        if (qty <= 0) throw new IllegalArgumentException("Deduction quantity must be positive.");
        if (qty > this.stockQuantity) {
            throw new InsufficientStockException(this.id, qty, this.stockQuantity);
        }
        this.stockQuantity -= qty;
    }
    ```
- **File**: `src/com/grocery/model/BillItem.java`
  - Encapsulates line item pricing, automatic tax recalculation, and discount deduction behind `recalculate()`.
- **File**: `src/com/grocery/model/User.java`
  - Protects passwords and role assignments with immutable or validated setters.

---

## 3. Principle 2: Inheritance

### Definition
Inheritance allows specialized classes (subclasses) to inherit common attributes and behaviors from a generalized parent class (superclass), promoting code reuse and establishing an *is-a* relationship.

### Application in this Project
All retail items share common properties (ID, name, base price, stock, threshold), but different departments have specialized attributes and tax obligations.

```mermaid
classDiagram
    Product <|-- PerishableProduct
    Product <|-- PackagedFoodProduct
    Product <|-- BeverageProduct
    Product <|-- HouseholdProduct
    Product <|-- PersonalCareProduct
    Product <|-- WeighedProduceProduct

    class Product {
        <<abstract>>
        -String id
        -String name
        -double basePrice
        -int stockQuantity
        +deductStock(qty)
        +isLowStock()
        +getTaxRate()* double
        +getCategoryName()* String
    }
    class PerishableProduct {
        -LocalDate expiryDate
        +isExpired() boolean
        +daysUntilExpiry() long
        +getTaxRate() double (5%)
    }
    class PackagedFoodProduct {
        -double netWeightGrams
        +getTaxRate() double (12%)
    }
    class BeverageProduct {
        -double volumeMl
        -boolean carbonated
        +getTaxRate() double (12% or 18%)
    }
    class HouseholdProduct {
        -boolean hazardousWarning
        +getTaxRate() double (18%)
    }
    class PersonalCareProduct {
        -String brand
        +getTaxRate() double (18%)
    }
    class WeighedProduceProduct {
        -double tareWeightKg
        -boolean organic
        +calculateNetPrice(grossWeightKg) double
        +getTaxRate() double (0% or 5%)
    }
```

- **Files**:
  1. `PerishableProduct.java`: Extends `Product` to add `expiryDate`, `isExpired()`, and `daysUntilExpiry()`.
  2. `PackagedFoodProduct.java`: Extends `Product` to add `netWeightGrams`.
  3. `BeverageProduct.java`: Extends `Product` to add `volumeMl` and `isCarbonated`.
  4. `HouseholdProduct.java`: Extends `Product` to add `hazardousWarning`.
  5. `PersonalCareProduct.java`: Extends `Product` to add `brand`.
  6. `WeighedProduceProduct.java`: Extends `Product` to add `tareWeightKg`, `organic` status, and `calculateNetPrice()`. (Matching PPT Slide 4: Packaged Goods vs Weighed Produce).

---

## 4. Principle 3: Polymorphism

### Definition
Polymorphism allows objects of different subclasses to be treated through a uniform superclass reference, with the actual method execution determined dynamically at runtime (Dynamic Method Dispatch).

### Application in this Project

#### A. Polymorphic Tax Calculations
When the `BillingService` or `BillItem` calculates the total tax, it simply invokes:
```java
double taxRate = product.getTaxRate();
```
At runtime, Java automatically calls the appropriate implementation:
- `PerishableProduct.getTaxRate()` $\rightarrow$ returns `0.05` (5% GST)
- `PackagedFoodProduct.getTaxRate()` $\rightarrow$ returns `0.12` (12% GST)
- `BeverageProduct.getTaxRate()` $\rightarrow$ returns `0.18` if carbonated, else `0.12`
- `HouseholdProduct.getTaxRate()` $\rightarrow$ returns `0.18` (18% GST)
- `PersonalCareProduct.getTaxRate()` $\rightarrow$ returns `0.18` (18% GST)

*Benefit*: Zero `switch` or `if/else` statements in the billing engine. Adding a new department requires only creating a new subclass without touching the POS engine.

#### B. Strategy Pattern for Dynamic Discounts
Discounts are modeled polymorphically via the `DiscountPolicy` hierarchy:
- Base: `DiscountPolicy.java` (`abstract double calculateDiscount(Product p, int qty)`)
- Implementations:
  - `NoDiscount`: Returns `0.0` (Null Object Pattern)
  - `BulkDiscount`: Returns 10% off when quantity $\ge 5$
  - `SeasonalDiscount`: Returns 15% promotional holiday discount
  - `MemberLoyaltyDiscount`: Returns 5% off for registered club members
  - `CategoryDiscount`: Returns 15% off only for items matching a target category (e.g. Household)
  - `TieredOrderDiscount`: Evaluates order total (e.g. Spend ₹1000+, get ₹100 off)

---

## 5. Principle 4: Interfaces & Abstraction

### Definition
An interface defines a public contract without prescribing implementation details, enforcing loose coupling and adherence to the Dependency Inversion Principle.

### Application in this Project
- **File**: `src/com/grocery/payment/Payable.java`
  ```java
  public interface Payable {
      boolean processPayment(double amount);
      String getPaymentMode();
      String getTransactionId();
      String getConfirmationMessage();
  }
  ```
- **Implementations**:
  1. `CashPayment.java`: Validates tendered amount, calculates change due.
  2. `UPIPayment.java`: Simulates VPA verification and returns mock UPI reference.
  3. `CardPayment.java`: Masking credit/debit card numbers, simulating authorization.

The `BillingService.checkout()` method accepts any object implementing `Payable`:
```java
public CheckoutResult checkout(Payable paymentMethod, ...) {
    boolean success = paymentMethod.processPayment(grandTotal);
    // ...
}
```
*Benefit*: If the store integrates a new payment method (e.g., Sodexo Meal Voucher, Crypto, or NetBanking), no existing checkout logic changes.

---

## 6. Viva Preparation: Sample Questions & Answers

**Q1: Why did you make `Product` an abstract class instead of a regular class?**  
*Answer*: In a real grocery store, a customer never buys a generic "Product"; they buy specific items like milk (`PerishableProduct`) or flour (`PackagedFoodProduct`). An abstract class prevents instantiation of incomplete products while defining common state and enforcing abstract methods (`getTaxRate()`, `getCategoryName()`) on all subclasses.

**Q2: How does the system prevent negative stock or inventory corruption?**  
*Answer*: Through Encapsulation in `Product.deductStock(qty)`. It checks if requested quantity exceeds available quantity. If it does, it throws a custom checked exception `InsufficientStockException`, halting checkout before any file mutation occurs.

**Q3: How is Polymorphism used in the billing engine?**  
*Answer*: In `BillItem`, `product.getTaxRate()` is invoked on the abstract `Product` reference. Dynamic method dispatch resolves the tax rate at runtime based on the actual subclass object, avoiding hardcoded `if-else` category ladders.

**Q4: How does the system support role-based security?**  
*Answer*: Through `AuthService` and `UserRole` (`MANAGER` vs `CASHIER`). Cashiers have access to the POS checkout counter, but managerial features (adding products, deleting products, creating/deleting user accounts) are protected by `isManagerLoggedIn()` checks.

**Q5: What is Pessimistic Row-Level Locking and why did you choose it over Optimistic Locking?**  
*Answer*: In grocery supermarts during peak hours, multiple cashiers often attempt to scan and bill the last unit of a high-demand item simultaneously. Optimistic locking allows both transactions to proceed and fails one at commit time, leading to frustrating cashier retries. Our system implements Pessimistic Row-Level Locking (`SELECT ... FOR UPDATE` via `PessimisticLockManager`). Cashier A acquires an exclusive padlock on the row; Cashier B's checkout thread is parked in a FIFO Wait Queue. Once Cashier A commits (stock decrements 1 to 0), Cashier B wakes up, verifies zero available stock, and cleanly aborts the item with an automatic ACID rollback, preventing any negative stock or dirty writes.

**Q6: What is Third Normal Form (3NF) and how is it implemented?**  
*Answer*: We implemented an embedded relational database via `DatabaseManager.java`. The schema eliminates transitive dependencies: `categories` table stores tax rates and category codes; `products` references `categories` via foreign keys; `sales_orders` stores the order header; and `order_line_items` decomposes individual line items referencing `sales_orders` and `products`. This eliminates update anomalies and data duplication.

**Q7: How does the system integrate with retail hardware peripherals?**  
*Answer*:
1. **Barcode Scanners (UniversalPOS / JavaPOS)**: Handheld USB HID barcode scanners transmit character bursts with < 50ms latency ending in an Enter key. `BarcodeScannerHandler` intercepts global key events, detects scanner cadence, resolves the product ID, and automatically appends it to the active cart with audio confirmation, keeping cashier hands free.
2. **Thermal Receipt Printers (ESC/POS)**: `EscPosEncoder` translates finalized bills into raw Epson ESC/POS binary command streams (`ESC @` initialize, `ESC a` center alignment, `ESC E` bolding, `GS k` Code128 thermal barcode, and `GS V` paper cutter actuation) which can be streamed directly to 80mm thermal receipt printers or exported as `.bin` files.

**Q8: How do you prevent GUI freezing or stuttering during continuous scanning and checkout?**  
*Answer*: We offload heavy database queries, sales reporting aggregates, and checkout disk I/O to background `SwingWorker` worker threads. This guarantees that Java Swing's Event Dispatch Thread (EDT) remains 100% responsive, preventing any UI lag while cashiers scan items rapidly.
