
package com.example.ecommerce.inventory.repo;

import com.example.ecommerce.inventory.model.InventoryItem;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InventoryRepository {

    private final Map<String, InventoryItem> inventory = new ConcurrentHashMap<>();

    public InventoryItem save(InventoryItem item) {
        inventory.put(item.getItemId(), item);
        return item;
    }

    public Optional<InventoryItem> findByItemId(String itemId) {
        return Optional.ofNullable(inventory.get(itemId));
    }

    public List<InventoryItem> findAll() {
        return new ArrayList<>(inventory.values());
    }

    public void deleteAll() {
        inventory.clear();
    }
}
