package com.example.ecommerce.order.model;

import java.math.BigDecimal;

public class OrderItem {
    private final String itemId;
    private final int quantity;
    private final BigDecimal unitPrice;

    public OrderItem(String itemId, int quantity, BigDecimal unitPrice) {
        if (itemId == null || itemId.isBlank()) throw new IllegalArgumentException("itemId must not be blank");
        if (quantity <= 0) throw new IllegalArgumentException("quantity must be > 0");
        if (unitPrice == null || unitPrice.signum() < 0) throw new IllegalArgumentException("unitPrice must be >= 0");
        this.itemId = itemId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public String getItemId() { return itemId; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
}
