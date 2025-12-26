package com.example.ecommerce.cart.model;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class Cart {
    private final String customerId;
    private final Map<String, CartItem> itemsByItemId = Collections.synchronizedMap(new LinkedHashMap<>());
    private final Clock clock;
    private Instant updatedAt;

    public Cart(String customerId, Clock clock) {
        if (customerId == null || customerId.isBlank()) throw new IllegalArgumentException("customerId must not be blank");
        if (clock == null) throw new IllegalArgumentException("clock must not be null");
        this.customerId = customerId;
        this.clock = clock;
        this.updatedAt = clock.instant();
    }

    public String getCustomerId() { return customerId; }

    public Collection<CartItem> getItems() {
        synchronized (itemsByItemId) {
            return new java.util.ArrayList<>(itemsByItemId.values());
        }
    }

    public Instant getUpdatedAt() { return updatedAt; }

    public void updateModifiedTimestamp() { this.updatedAt = clock.instant(); }

    public CartItem upsertItem(CartItem item) {
        itemsByItemId.put(item.getItemId(), item);
        updateModifiedTimestamp();
        return item;
    }

    public boolean removeItem(String itemId) {
        boolean removed = itemsByItemId.remove(itemId) != null;
        if (removed) updateModifiedTimestamp();
        return removed;
    }

    public CartItem getItem(String itemId) {
        return itemsByItemId.get(itemId);
    }

    public boolean isEmpty() { return itemsByItemId.isEmpty(); }

    public void clear() {
        itemsByItemId.clear();
        updateModifiedTimestamp();
    }
}
