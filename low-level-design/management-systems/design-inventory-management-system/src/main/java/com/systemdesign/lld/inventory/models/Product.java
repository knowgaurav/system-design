package com.systemdesign.lld.inventory.models;

import com.systemdesign.lld.inventory.enums.Category;
import com.systemdesign.lld.inventory.exceptions.InventoryException;

public record Product(String sku, String name, Category category) {
    public Product {
        if (sku.isBlank()) {
            throw new InventoryException("Missing SKU");
        }
    }
}
