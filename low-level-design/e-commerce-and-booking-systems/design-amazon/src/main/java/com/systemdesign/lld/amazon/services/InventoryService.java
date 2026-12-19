package com.systemdesign.lld.amazon.services;

import com.systemdesign.lld.amazon.OnlineShoppingSystem;
import com.systemdesign.lld.amazon.models.Product;

public record InventoryService(OnlineShoppingSystem shop) {
    public void stock(Product product, int units) {
        shop.list(product.sku(), product.price(), units, product.category().name());
    }
}
