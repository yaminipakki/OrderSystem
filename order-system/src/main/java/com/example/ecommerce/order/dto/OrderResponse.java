package com.example.ecommerce.order.dto;

import com.example.ecommerce.order.model.Order;
import com.example.ecommerce.order.model.OrderItem;
import com.example.ecommerce.order.model.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class OrderResponse {

    private final String id;
    private final String customerId;
    private final List<OrderItemResponse> items;

    private final BigDecimal subtotal;
    private final BigDecimal discount;
    private final BigDecimal taxableSubtotal;
    private final BigDecimal tax;
    private final BigDecimal total;

    private final Instant createdAt;
    private final OrderStatus status;

    public OrderResponse(String id,
                         String customerId,
                         List<OrderItemResponse> items,
                         BigDecimal subtotal,
                         BigDecimal discount,
                         BigDecimal taxableSubtotal,
                         BigDecimal tax,
                         BigDecimal total,
                         Instant createdAt,
                         OrderStatus status) {
        this.id = id;
        this.customerId = customerId;
        this.items = items;
        this.subtotal = subtotal;
        this.discount = discount;
        this.taxableSubtotal = taxableSubtotal;
        this.tax = tax;
        this.total = total;
        this.createdAt = createdAt;
        this.status = status;
    }

    public static OrderResponse from(Order o) {
        List<OrderItemResponse> items = o.getItems().stream()
                .map(OrderItemResponse::from)
                .toList();

        return new OrderResponse(
                o.getId(),
                o.getCustomerId(),
                items,
                o.getSubtotal(),
                o.getDiscount(),
                o.getTaxableSubtotal(),
                o.getTax(),
                o.getTotal(),
                o.getCreatedAt(),
                o.getStatus()
        );
    }

    public String getId() { return id; }
    public String getCustomerId() { return customerId; }
    public List<OrderItemResponse> getItems() { return items; }

    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getDiscount() { return discount; }
    public BigDecimal getTaxableSubtotal() { return taxableSubtotal; }
    public BigDecimal getTax() { return tax; }
    public BigDecimal getTotal() { return total; }

    public Instant getCreatedAt() { return createdAt; }
    public OrderStatus getStatus() { return status; }

    public static class OrderItemResponse {
        private final String itemId;
        private final int quantity;
        private final BigDecimal unitPrice;

        public OrderItemResponse(String itemId, int quantity, BigDecimal unitPrice) {
            this.itemId = itemId;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
        }

        public static OrderItemResponse from(OrderItem i) {
            return new OrderItemResponse(i.getItemId(), i.getQuantity(), i.getUnitPrice());
        }

        public String getItemId() { return itemId; }
        public int getQuantity() { return quantity; }
        public BigDecimal getUnitPrice() { return unitPrice; }
    }
}
