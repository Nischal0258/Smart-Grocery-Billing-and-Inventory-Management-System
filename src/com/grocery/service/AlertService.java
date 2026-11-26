package com.grocery.service;

import com.grocery.model.PerishableProduct;
import com.grocery.model.Product;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service generating proactive system alerts for stock deficiencies and product expirations.
 */
public class AlertService {

    public List<Product> filterLowStock(List<Product> products) {
        if (products == null) return new ArrayList<>();
        return products.stream()
                .filter(Product::isLowStock)
                .collect(Collectors.toList());
    }

    /**
     * Returns products with zero stock (completely out of stock).
     */
    public List<Product> filterOutOfStock(List<Product> products) {
        if (products == null) return new ArrayList<>();
        return products.stream()
                .filter(p -> p.getStockQuantity() == 0)
                .collect(Collectors.toList());
    }

    public List<PerishableProduct> filterExpired(List<Product> products) {
        if (products == null) return new ArrayList<>();
        return products.stream()
                .filter(p -> p instanceof PerishableProduct)
                .map(p -> (PerishableProduct) p)
                .filter(PerishableProduct::isExpired)
                .collect(Collectors.toList());
    }

    public List<PerishableProduct> filterNearExpiry(List<Product> products, int daysThreshold) {
        if (products == null) return new ArrayList<>();
        return products.stream()
                .filter(p -> p instanceof PerishableProduct)
                .map(p -> (PerishableProduct) p)
                .filter(p -> !p.isExpired() && p.daysUntilExpiry() <= daysThreshold)
                .collect(Collectors.toList());
    }
}
