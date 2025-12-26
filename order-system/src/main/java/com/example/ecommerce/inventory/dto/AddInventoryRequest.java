
package com.example.ecommerce.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class AddInventoryRequest {

    @NotBlank(message = "itemId is required")
    private String itemId;

    @Min(value = 1, message = "quantity must be at least 1")
    private int quantity;

    public AddInventoryRequest() {}

    public AddInventoryRequest(String itemId, int quantity) {
        this.itemId = itemId;
        this.quantity = quantity;
    }

    public String getItemId() { return itemId; }
    public int getQuantity() { return quantity; }

    public void setItemId(String itemId) { this.itemId = itemId; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}
