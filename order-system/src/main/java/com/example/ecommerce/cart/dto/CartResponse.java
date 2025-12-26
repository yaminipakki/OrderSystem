package com.example.ecommerce.cart.dto;

import com.example.ecommerce.cart.model.Cart;
import com.example.ecommerce.cart.model.CartItem;

import java.time.Instant;
import java.util.List;

public class CartResponse {
    private String customerId;
    private List<CartItemResponse> items;
    private Instant updatedAt;

    public static CartResponse from(Cart cart) {
        CartResponse r = new CartResponse();
        r.customerId = cart.getCustomerId();
        r.items = cart.getItems().stream().map(CartItemResponse::from).toList();
        r.updatedAt = cart.getUpdatedAt();
        return r;
    }

    public String getCustomerId() { return customerId; }
    public List<CartItemResponse> getItems() { return items; }
    public Instant getUpdatedAt() { return updatedAt; }

    public static class CartItemResponse {
        private String itemId;
        private int quantity;
        private java.math.BigDecimal unitPrice;

        public static CartItemResponse from(CartItem item) {
            CartItemResponse r = new CartItemResponse();
            r.itemId = item.getItemId();
            r.quantity = item.getQuantity();
            r.unitPrice = item.getUnitPrice();
            return r;
        }

        public String getItemId() { return itemId; }
        public int getQuantity() { return quantity; }
        public java.math.BigDecimal getUnitPrice() { return unitPrice; }
    }
}
