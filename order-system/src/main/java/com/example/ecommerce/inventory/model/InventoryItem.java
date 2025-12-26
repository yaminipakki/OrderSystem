
package com.example.ecommerce.inventory.model;

import java.util.concurrent.atomic.AtomicInteger;

public class InventoryItem {
    private final String itemId;
    private final AtomicInteger available;
    private final AtomicInteger reserved;

    public InventoryItem(String itemId, int quantity) {
        this.itemId = itemId;
        this.available = new AtomicInteger(quantity);
        this.reserved = new AtomicInteger(0);
    }

    public String getItemId() { return itemId; }
    public int getAvailable() { return available.get(); }
    public int getReserved() { return reserved.get(); }

    public synchronized boolean reserve(int qty) {
        if (available.get() < qty) return false;
        available.addAndGet(-qty);
        reserved.addAndGet(qty);
        return true;
    }

    public synchronized void release(int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Release quantity must be greater than 0");
        }
        if (reserved.get() < qty) {
            throw new IllegalStateException("Cannot release " + qty + " units. Only " + reserved.get() + " units are reserved.");
        }
        reserved.addAndGet(-qty);
        available.addAndGet(qty);
    }

    public synchronized void addStock(int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("Add stock quantity must be greater than 0");
        }
        available.addAndGet(qty);
    }
}
