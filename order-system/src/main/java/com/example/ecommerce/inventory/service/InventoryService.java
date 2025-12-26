
package com.example.ecommerce.inventory.service;

import com.example.ecommerce.exception.BadRequestException;
import com.example.ecommerce.inventory.model.InventoryItem;
import com.example.ecommerce.inventory.repo.InventoryRepository;
import org.springframework.stereotype.Service;

@Service
public class InventoryService {

    private final InventoryRepository repo;

    public InventoryService(InventoryRepository repo) {
        this.repo = repo;
    }

    public void addStock(String itemId, int quantity) {
        if (quantity <= 0) {
            throw new BadRequestException("Quantity must be greater than 0");
        }

        InventoryItem existing = repo.findByItemId(itemId).orElse(null);
        if (existing != null) {
            existing.addStock(quantity);
        } else {
            repo.save(new InventoryItem(itemId, quantity));
        }
    }

    public void reserve(String itemId, int quantity) {
        InventoryItem item = repo.findByItemId(itemId)
                .orElseThrow(() -> new BadRequestException("No inventory for item: " + itemId));
        boolean ok = item.reserve(quantity);
        if (!ok) {
            throw new BadRequestException("Insufficient stock for item: " + itemId);
        }
    }

    public void release(String itemId, int quantity) {
        repo.findByItemId(itemId)
                .ifPresent(i -> i.release(quantity));
    }
}
