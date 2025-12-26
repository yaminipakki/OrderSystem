
package com.example.ecommerce.inventory.api;

import com.example.ecommerce.inventory.dto.AddInventoryRequest;
import com.example.ecommerce.inventory.dto.InventoryResponse;
import com.example.ecommerce.inventory.model.InventoryItem;
import com.example.ecommerce.inventory.repo.InventoryRepository;
import com.example.ecommerce.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;
    private final InventoryRepository inventoryRepository;

    public InventoryController(InventoryService inventoryService, InventoryRepository inventoryRepository) {
        this.inventoryService = inventoryService;
        this.inventoryRepository = inventoryRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryResponse addStock(@Valid @RequestBody AddInventoryRequest request) {
        inventoryService.addStock(request.getItemId(), request.getQuantity());
        InventoryItem item = inventoryRepository.findByItemId(request.getItemId())
                .orElseThrow(() -> new RuntimeException("Failed to add inventory"));
        return InventoryResponse.from(item);
    }

    @GetMapping("/{itemId}")
    public InventoryResponse getInventory(@PathVariable("itemId") String itemId) {
        InventoryItem item = inventoryRepository.findByItemId(itemId)
                .orElseThrow(() -> new com.example.ecommerce.exception.NotFoundException("Inventory not found for item: " + itemId));
        return InventoryResponse.from(item);
    }

    @GetMapping
    public List<InventoryResponse> getAllInventory() {
        return inventoryRepository.findAll().stream()
                .map(InventoryResponse::from)
                .collect(Collectors.toList());
    }
}
