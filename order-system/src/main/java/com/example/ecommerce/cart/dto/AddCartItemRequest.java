package com.example.ecommerce.cart.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public class AddCartItemRequest {

    @NotBlank(message = "itemId is required")
    private String itemId;

    @Min(value = 1, message = "quantity must be >= 1")
    private int quantity;

    @DecimalMin(value = "0.0", inclusive = true, message = "unitPrice must be >= 0")
    private BigDecimal unitPrice;

    public AddCartItemRequest() {}

    public String getItemId() { return itemId; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
}
