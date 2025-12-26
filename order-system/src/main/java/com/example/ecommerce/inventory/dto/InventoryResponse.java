
package com.example.ecommerce.inventory.dto;

import com.example.ecommerce.inventory.model.InventoryItem;

public class InventoryResponse {
    private final String itemId;
    private final int available;
    private final int reserved;

    public InventoryResponse(String itemId, int available, int reserved) {
        this.itemId = itemId;
        this.available = available;
        this.reserved = reserved;
    }

    public static InventoryResponse from(InventoryItem item) {
        return new InventoryResponse(
                item.getItemId(),
                item.getAvailable(),
                item.getReserved()
        );
    }

    public String getItemId() { return itemId; }
    public int getAvailable() { return available; }
    public int getReserved() { return reserved; }
}
