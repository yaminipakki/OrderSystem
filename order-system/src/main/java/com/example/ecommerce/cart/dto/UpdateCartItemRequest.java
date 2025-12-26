package com.example.ecommerce.cart.dto;

import jakarta.validation.constraints.Min;

public class UpdateCartItemRequest {

    @Min(value = 1, message = "quantity must be >= 1")
    private int quantity;

    public UpdateCartItemRequest() {}

    public int getQuantity() { return quantity; }
}
