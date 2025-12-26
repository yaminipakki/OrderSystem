package com.example.ecommerce.inventory;

import com.example.ecommerce.exception.BadRequestException;
import com.example.ecommerce.inventory.model.InventoryItem;
import com.example.ecommerce.inventory.repo.InventoryRepository;
import com.example.ecommerce.inventory.service.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InventoryServiceTest {

    private InventoryRepository repository;
    private InventoryService service;

    @BeforeEach
    void setUp() {
        repository = new InventoryRepository();
        service = new InventoryService(repository);
    }

    @Test
    void addStock_shouldCreateNewInventoryItem_whenItemDoesNotExist() {
        // When
        service.addStock("item1", 100);

        // Then
        InventoryItem item = repository.findByItemId("item1").orElse(null);
        assertNotNull(item);
        assertEquals(100, item.getAvailable());
        assertEquals(0, item.getReserved());
    }

    @Test
    void addStock_shouldAddToExistingInventory_whenItemExists() {
        // Given - existing inventory
        service.addStock("item1", 100);

        // When - add more stock
        service.addStock("item1", 50);

        // Then - should have 150 total, not replaced to 50
        InventoryItem item = repository.findByItemId("item1").orElse(null);
        assertNotNull(item);
        assertEquals(150, item.getAvailable());
        assertEquals(0, item.getReserved());
    }

    @Test
    void addStock_shouldAddToExistingInventory_multipleAdds() {
        // Given
        service.addStock("item1", 100);
        service.addStock("item1", 25);
        service.addStock("item1", 75);

        // Then
        InventoryItem item = repository.findByItemId("item1").orElse(null);
        assertNotNull(item);
        assertEquals(200, item.getAvailable());
    }

    @Test
    void addStock_shouldThrowException_whenQuantityIsZero() {
        // When/Then
        BadRequestException exception = assertThrows(BadRequestException.class, () -> {
            service.addStock("item1", 0);
        });
        assertEquals("Quantity must be greater than 0", exception.getMessage());
    }

    @Test
    void addStock_shouldThrowException_whenQuantityIsNegative() {
        // When/Then
        BadRequestException exception = assertThrows(BadRequestException.class, () -> {
            service.addStock("item1", -10);
        });
        assertEquals("Quantity must be greater than 0", exception.getMessage());
    }

    @Test
    void addStock_shouldNotAffectReservedQuantity() {
        // Given - item with some reserved inventory
        service.addStock("item1", 100);
        service.reserve("item1", 30);

        // When - add more stock
        service.addStock("item1", 50);

        // Then - reserved should stay the same, available should increase
        InventoryItem item = repository.findByItemId("item1").orElse(null);
        assertNotNull(item);
        assertEquals(120, item.getAvailable()); // 70 + 50
        assertEquals(30, item.getReserved());
    }

    @Test
    void reserve_shouldThrowException_whenItemDoesNotExist() {
        // When/Then
        BadRequestException exception = assertThrows(BadRequestException.class, () -> {
            service.reserve("nonexistent", 10);
        });
        assertEquals("No inventory for item: nonexistent", exception.getMessage());
    }

    @Test
    void reserve_shouldThrowException_whenInsufficientStock() {
        // Given
        service.addStock("item1", 50);

        // When/Then
        BadRequestException exception = assertThrows(BadRequestException.class, () -> {
            service.reserve("item1", 100);
        });
        assertEquals("Insufficient stock for item: item1", exception.getMessage());
    }

    @Test
    void reserve_shouldSucceed_whenSufficientStock() {
        // Given
        service.addStock("item1", 100);

        // When
        service.reserve("item1", 30);

        // Then
        InventoryItem item = repository.findByItemId("item1").orElse(null);
        assertNotNull(item);
        assertEquals(70, item.getAvailable());
        assertEquals(30, item.getReserved());
    }

    @Test
    void release_shouldAddBackToAvailable() {
        // Given
        service.addStock("item1", 100);
        service.reserve("item1", 30);

        // When
        service.release("item1", 30);

        // Then
        InventoryItem item = repository.findByItemId("item1").orElse(null);
        assertNotNull(item);
        assertEquals(100, item.getAvailable());
        assertEquals(0, item.getReserved());
    }

    @Test
    void release_shouldDoNothing_whenItemDoesNotExist() {
        // When/Then - should not throw exception
        assertDoesNotThrow(() -> service.release("nonexistent", 10));
    }
}
