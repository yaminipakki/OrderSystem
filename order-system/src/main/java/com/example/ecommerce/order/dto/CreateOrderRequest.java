package com.example.ecommerce.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class CreateOrderRequest {

    @NotBlank(message = "customerId is required")
    private String customerId;

    @NotEmpty(message = "items must not be empty")
    @Valid
    private List<CreateOrderItemRequest> items;

    private String couponCode;

    public CreateOrderRequest() {}

    public CreateOrderRequest(String customerId, List<CreateOrderItemRequest> items) {
        this.customerId = customerId;
        this.items = items;
    }

    public CreateOrderRequest(String customerId, List<CreateOrderItemRequest> items, String couponCode) {
        this.customerId = customerId;
        this.items = items;
        this.couponCode = couponCode;
    }

    public String getCustomerId() { return customerId; }
    public List<CreateOrderItemRequest> getItems() { return items; }
    public String getCouponCode() { return couponCode; }

    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public void setItems(List<CreateOrderItemRequest> items) { this.items = items; }
    public void setCouponCode(String couponCode) { this.couponCode = couponCode; }
}
