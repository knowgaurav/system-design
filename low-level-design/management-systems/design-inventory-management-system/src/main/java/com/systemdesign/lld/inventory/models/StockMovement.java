package com.systemdesign.lld.inventory.models;

import com.systemdesign.lld.inventory.enums.MovementType;

public record StockMovement(String site, String sku, int delta, String reason) {
    public MovementType type() {
        return switch (reason) {
            case "supplier" -> MovementType.REORDER;
            case "receipt" -> MovementType.RECEIPT;
            case "issue" -> MovementType.ISSUE;
            default -> MovementType.TRANSFER;
        };
    }
}
