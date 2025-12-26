
package com.example.ecommerce.inventory;

import com.example.ecommerce.inventory.service.InventoryService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class InventoryDataSeeder implements ApplicationRunner {

    private final InventoryService inventoryService;

    public InventoryDataSeeder(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @Override
    public void run(ApplicationArguments args) {
        inventoryService.addStock("ITEM-1", 10_000);
        inventoryService.addStock("ITEM-2", 10_000);
    }
}
