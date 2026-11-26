package com.grocery.dao;

import com.grocery.model.*;
import com.grocery.util.DateHelper;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

/**
 * Data Access Object for Products stored in CSV.
 * Uses Polymorphic factory construction to instantiate the proper Product subclass.
 */
public class ProductDAO {
    private final File dataFile;
    private final Map<String, Product> productMap = new LinkedHashMap<>();

    public ProductDAO(String filePath) {
        this.dataFile = new File(filePath);
        ensureFileExists();
        load();
    }

    private void ensureFileExists() {
        if (!dataFile.exists()) {
            File parent = dataFile.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            seedDefaults();
        }
    }

    public synchronized void seedDefaults() {
        productMap.clear();

        // 1. Perishable Goods (5% GST, Expiry tracking)
        addProductMemory(new PerishableProduct("P101", "Amul Taaza Milk 500ml", 28.00, 45, 15, LocalDate.now().plusDays(2)));
        addProductMemory(new PerishableProduct("P102", "Fresh Farm Brown Eggs 6pk", 48.00, 30, 10, LocalDate.now().plusDays(6)));
        addProductMemory(new PerishableProduct("P103", "Britannia Brown Bread 400g", 45.00, 25, 8, LocalDate.now().plusDays(4)));
        addProductMemory(new PerishableProduct("P104", "Mother Dairy Paneer 200g", 90.00, 20, 5, LocalDate.now().plusDays(5)));
        addProductMemory(new PerishableProduct("P105", "Amul Salted Butter 100g", 56.00, 50, 12, LocalDate.now().plusMonths(3)));

        // 2. Packaged Food (12% GST, Net Weight)
        addProductMemory(new PackagedFoodProduct("P201", "Maggi 2-Minute Noodles 70g", 14.00, 120, 25, 70));
        addProductMemory(new PackagedFoodProduct("P202", "Aashirvaad Shudh Chakki Atta 5kg", 275.00, 40, 10, 5000));
        addProductMemory(new PackagedFoodProduct("P203", "Tata Salt Iodized 1kg", 25.00, 80, 20, 1000));
        addProductMemory(new PackagedFoodProduct("P204", "Fortune Sunlite Refined Oil 1L", 145.00, 35, 10, 910));
        addProductMemory(new PackagedFoodProduct("P205", "Parle-G Gold Biscuits 1kg", 120.00, 60, 15, 1000));

        // 3. Beverages (12% - 18% GST, Volume, Carbonation)
        addProductMemory(new BeverageProduct("P301", "Coca-Cola 750ml PET", 40.00, 50, 15, 750, true));
        addProductMemory(new BeverageProduct("P302", "Real Mixed Fruit Juice 1L", 115.00, 30, 8, 1000, false));
        addProductMemory(new BeverageProduct("P303", "Bisleri Mineral Water 1L", 20.00, 100, 25, 1000, false));
        addProductMemory(new BeverageProduct("P304", "Red Bull Energy Drink 250ml", 125.00, 25, 6, 250, true));

        // 4. Household Supplies (18% GST, Hazardous Warning)
        addProductMemory(new HouseholdProduct("P401", "Vim Dishwash Gel 500ml", 95.00, 40, 10, false));
        addProductMemory(new HouseholdProduct("P402", "Surf Excel Matic Front Load 2kg", 460.00, 20, 5, true));
        addProductMemory(new HouseholdProduct("P403", "Harpic Disinfectant Cleaner 1L", 175.00, 22, 6, true));
        addProductMemory(new HouseholdProduct("P404", "Godrej aer Pocket Bathroom 10g", 60.00, 45, 12, false));

        // 5. Personal Care (18% GST, Brand)
        addProductMemory(new PersonalCareProduct("P501", "Dettol Original Soap 125g x 3", 145.00, 35, 8, "Dettol"));
        addProductMemory(new PersonalCareProduct("P502", "Colgate MaxFresh Toothpaste 150g", 98.00, 50, 12, "Colgate"));
        addProductMemory(new PersonalCareProduct("P503", "Head & Shoulders Shampoo 340ml", 280.00, 18, 5, "P&G"));

        // 6. Weighed Produce (Slide 4: Packaged Goods vs Weighed Produce)
        addProductMemory(new WeighedProduceProduct("P601", "Fresh Farm Tomatoes (Kg)", 35.00, 80, 15, 0.05, false, "Local Mandi"));
        addProductMemory(new WeighedProduceProduct("P602", "Shimla Royal Apples (Kg)", 180.00, 45, 10, 0.05, true, "Shimla"));
        addProductMemory(new WeighedProduceProduct("P603", "Robusta Ripe Bananas (Kg)", 48.00, 60, 12, 0.02, false, "Andhra Farm"));

        save();
    }

    private void addProductMemory(Product p) {
        productMap.put(p.getId().toUpperCase(), p);
    }

    public synchronized void load() {
        productMap.clear();
        if (!dataFile.exists()) {
            seedDefaults();
            return;
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(dataFile), StandardCharsets.UTF_8))) {
            String line;
            boolean isHeader = true;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                if (isHeader) {
                    isHeader = false;
                    continue;
                }
                String[] p = line.split(",", -1);
                if (p.length < 6) continue;

                String id = p[0].trim();
                String name = p[1].trim();
                String code = p[2].trim().toUpperCase();
                double basePrice = Double.parseDouble(p[3].trim());
                int stock = Integer.parseInt(p[4].trim());
                int threshold = Integer.parseInt(p[5].trim());

                String extra1 = p.length > 6 ? p[6].trim() : "";
                String extra2 = p.length > 7 ? p[7].trim() : "";

                Product product = createProductByCode(id, name, code, basePrice, stock, threshold, extra1, extra2);
                if (product != null) {
                    productMap.put(product.getId().toUpperCase(), product);
                }
            }
        } catch (Exception e) {
            System.err.println("Error reading products.csv: " + e.getMessage());
            if (productMap.isEmpty()) seedDefaults();
        }
    }

    private Product createProductByCode(String id, String name, String code, double price,
                                       int stock, int threshold, String extra1, String extra2) {
        switch (code) {
            case "PERISHABLE":
                LocalDate exp = DateHelper.parseDate(extra1);
                return new PerishableProduct(id, name, price, stock, threshold, exp);

            case "PACKAGED":
                double weight = extra1.isEmpty() ? 500.0 : Double.parseDouble(extra1);
                return new PackagedFoodProduct(id, name, price, stock, threshold, weight);

            case "BEVERAGE":
                double volume = extra1.isEmpty() ? 500.0 : Double.parseDouble(extra1);
                boolean carb = Boolean.parseBoolean(extra2);
                return new BeverageProduct(id, name, price, stock, threshold, volume, carb);

            case "HOUSEHOLD":
                boolean hazard = Boolean.parseBoolean(extra1);
                return new HouseholdProduct(id, name, price, stock, threshold, hazard);

            case "PERSONAL_CARE":
                String brand = extra1.isEmpty() ? "General" : extra1;
                return new PersonalCareProduct(id, name, price, stock, threshold, brand);

            case "WEIGHED_PRODUCE":
                double tare = extra1.isEmpty() ? 0.05 : Double.parseDouble(extra1);
                String[] extra2Parts = extra2.split(";", 2);
                boolean org = extra2Parts.length > 0 && Boolean.parseBoolean(extra2Parts[0]);
                String origin = extra2Parts.length > 1 ? extra2Parts[1] : "Local Farm";
                return new WeighedProduceProduct(id, name, price, stock, threshold, tare, org, origin);

            default:
                // Default fallback to Packaged
                return new PackagedFoodProduct(id, name, price, stock, threshold, 250);
        }
    }

    public synchronized void save() {
        try (PrintWriter writer = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(dataFile), StandardCharsets.UTF_8))) {
            writer.println("id,name,categoryCode,basePrice,stockQuantity,lowStockThreshold,extraParam1,extraParam2");
            for (Product p : productMap.values()) {
                String extra1 = "";
                String extra2 = "";

                if (p instanceof PerishableProduct) {
                    extra1 = DateHelper.formatDate(((PerishableProduct) p).getExpiryDate());
                } else if (p instanceof PackagedFoodProduct) {
                    extra1 = String.valueOf(((PackagedFoodProduct) p).getNetWeightGrams());
                } else if (p instanceof BeverageProduct) {
                    extra1 = String.valueOf(((BeverageProduct) p).getVolumeMl());
                    extra2 = String.valueOf(((BeverageProduct) p).isCarbonated());
                } else if (p instanceof HouseholdProduct) {
                    extra1 = String.valueOf(((HouseholdProduct) p).isHazardousWarning());
                } else if (p instanceof PersonalCareProduct) {
                    extra1 = ((PersonalCareProduct) p).getBrand();
                } else if (p instanceof WeighedProduceProduct) {
                    WeighedProduceProduct wp = (WeighedProduceProduct) p;
                    extra1 = String.valueOf(wp.getTareWeightKg());
                    extra2 = wp.isOrganic() + ";" + wp.getOriginRegion();
                }

                writer.printf("%s,%s,%s,%.2f,%d,%d,%s,%s%n",
                        p.getId(),
                        p.getName(),
                        p.getCategoryCode(),
                        p.getBasePrice(),
                        p.getStockQuantity(),
                        p.getLowStockThreshold(),
                        extra1,
                        extra2);
            }
        } catch (IOException e) {
            System.err.println("Failed to write products.csv: " + e.getMessage());
        }
    }

    public synchronized List<Product> getAllProducts() {
        return new ArrayList<>(productMap.values());
    }

    public synchronized Optional<Product> findById(String id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(productMap.get(id.trim().toUpperCase()));
    }

    public synchronized boolean addProduct(Product p) {
        if (p == null || productMap.containsKey(p.getId().toUpperCase())) {
            return false;
        }
        productMap.put(p.getId().toUpperCase(), p);
        save();
        return true;
    }

    public synchronized boolean updateProduct(Product p) {
        if (p == null || !productMap.containsKey(p.getId().toUpperCase())) {
            return false;
        }
        productMap.put(p.getId().toUpperCase(), p);
        save();
        return true;
    }

    public synchronized boolean deleteProduct(String id) {
        if (id == null) return false;
        Product removed = productMap.remove(id.trim().toUpperCase());
        if (removed != null) {
            save();
            return true;
        }
        return false;
    }
}
