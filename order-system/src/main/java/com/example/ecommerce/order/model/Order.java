package com.example.ecommerce.order.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Order {
    private final String id;
    private final String customerId;
    private final List<OrderItem> items = new ArrayList<>();

    private final BigDecimal subtotal;

    private final BigDecimal discount;

    private final BigDecimal taxableSubtotal;

    private final BigDecimal tax;
    private final BigDecimal total;

    private final Instant createdAt;

    private volatile OrderStatus status;

    public Order(String id,
                 String customerId,
                 List<OrderItem> items,
                 BigDecimal subtotal,
                 BigDecimal discount,
                 BigDecimal taxableSubtotal,
                 BigDecimal tax,
                 BigDecimal total,
                 Instant createdAt,
                 OrderStatus status) {

        this.id = id;
        this.customerId = customerId;
        if (items != null) {
            this.items.addAll(items);
        }
        this.subtotal = subtotal;
        this.discount = discount;
        this.taxableSubtotal = taxableSubtotal;
        this.tax = tax;
        this.total = total;
        this.createdAt = createdAt;
        this.status = status;
    }

    public String getId() { return id; }

    public String getCustomerId() { return customerId; }

    public List<OrderItem> getItems() { return Collections.unmodifiableList(items); }

    public BigDecimal getSubtotal() { return subtotal; }

    public BigDecimal getDiscount() { return discount; }

    public BigDecimal getTaxableSubtotal() { return taxableSubtotal; }

    public BigDecimal getTax() { return tax; }

    public BigDecimal getTotal() { return total; }

    public Instant getCreatedAt() { return createdAt; }

    public OrderStatus getStatus() { return status; }

    public void setStatus(OrderStatus status) {
        if (status != null) {
            this.status = status;
        }
    }
}
