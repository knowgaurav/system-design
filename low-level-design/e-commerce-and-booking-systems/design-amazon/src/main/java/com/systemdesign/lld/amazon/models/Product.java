package com.systemdesign.lld.amazon.models;

import com.systemdesign.lld.amazon.enums.ProductCategory;

public record Product(String sku, long price, ProductCategory category) {}
