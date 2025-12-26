package com.example.ecommerce.inventory;

import com.example.ecommerce.inventory.model.InventoryItem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InventoryItemTest {

    @Test
    void release_shouldThrowException_whenReleasingMoreThanReserved() {
        // Given
        InventoryItem item = new InventoryItem("item1", 100);
        item.reserve(30);

        // When/Then - trying to release more than reserved
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            item.release(50);
        });
        assertEquals("Cannot release 50 units. Only 30 units are reserved.", exception.getMessage());

        // Verify state hasn't changed
        assertEquals(70, item.getAvailable());
        assertEquals(30, item.getReserved());
    }

    @Test
    void release_shouldThrowException_whenReleasingFromZeroReserved() {
        // Given
        InventoryItem item = new InventoryItem("item1", 100);

        // When/Then
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            item.release(10);
        });
        assertEquals("Cannot release 10 units. Only 0 units are reserved.", exception.getMessage());

        // Verify state hasn't changed
        assertEquals(100, item.getAvailable());
        assertEquals(0, item.getReserved());
    }

    @Test
    void release_shouldThrowException_whenQuantityIsZero() {
        // Given
        InventoryItem item = new InventoryItem("item1", 100);
        item.reserve(30);

        // When/Then
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            item.release(0);
        });
        assertEquals("Release quantity must be greater than 0", exception.getMessage());
    }

    @Test
    void release_shouldThrowException_whenQuantityIsNegative() {
        // Given
        InventoryItem item = new InventoryItem("item1", 100);
        item.reserve(30);

        // When/Then
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            item.release(-5);
        });
        assertEquals("Release quantity must be greater than 0", exception.getMessage());
    }

    @Test
    void release_shouldSucceed_whenReleasingExactReservedAmount() {
        // Given
        InventoryItem item = new InventoryItem("item1", 100);
        item.reserve(30);

        // When
        item.release(30);

        // Then
        assertEquals(100, item.getAvailable());
        assertEquals(0, item.getReserved());
    }

    @Test
    void release_shouldSucceed_whenReleasingLessThanReserved() {
        // Given
        InventoryItem item = new InventoryItem("item1", 100);
        item.reserve(30);

        // When
        item.release(10);

        // Then
        assertEquals(80, item.getAvailable());
        assertEquals(20, item.getReserved());
    }

    @Test
    void release_multiplePartialReleases() {
        // Given
        InventoryItem item = new InventoryItem("item1", 100);
        item.reserve(50);

        // When
        item.release(10);
        item.release(20);
        item.release(15);

        // Then
        assertEquals(95, item.getAvailable());
        assertEquals(5, item.getReserved());
    }

    @Test
    void addStock_shouldIncreaseAvailableQuantity() {
        // Given
        InventoryItem item = new InventoryItem("item1", 100);

        // When
        item.addStock(50);

        // Then
        assertEquals(150, item.getAvailable());
        assertEquals(0, item.getReserved());
    }

    @Test
    void addStock_shouldNotAffectReservedQuantity() {
        // Given
        InventoryItem item = new InventoryItem("item1", 100);
        item.reserve(30);

        // When
        item.addStock(50);

        // Then
        assertEquals(120, item.getAvailable());
        assertEquals(30, item.getReserved());
    }

    @Test
    void addStock_shouldThrowException_whenQuantityIsZero() {
        // Given
        InventoryItem item = new InventoryItem("item1", 100);

        // When/Then
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            item.addStock(0);
        });
        assertEquals("Add stock quantity must be greater than 0", exception.getMessage());
    }

    @Test
    void addStock_shouldThrowException_whenQuantityIsNegative() {
        // Given
        InventoryItem item = new InventoryItem("item1", 100);

        // When/Then
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            item.addStock(-10);
        });
        assertEquals("Add stock quantity must be greater than 0", exception.getMessage());
    }

    @Test
    void reserve_shouldReturnFalse_whenInsufficientStock() {
        // Given
        InventoryItem item = new InventoryItem("item1", 50);

        // When
        boolean result = item.reserve(100);

        // Then
        assertFalse(result);
        assertEquals(50, item.getAvailable());
        assertEquals(0, item.getReserved());
    }

    @Test
    void reserve_shouldReturnTrue_whenSufficientStock() {
        // Given
        InventoryItem item = new InventoryItem("item1", 100);

        // When
        boolean result = item.reserve(50);

        // Then
        assertTrue(result);
        assertEquals(50, item.getAvailable());
        assertEquals(50, item.getReserved());
    }

    @Test
    void reserve_shouldHandleMultipleReservations() {
        // Given
        InventoryItem item = new InventoryItem("item1", 100);

        // When
        item.reserve(20);
        item.reserve(30);
        item.reserve(10);

        // Then
        assertEquals(40, item.getAvailable());
        assertEquals(60, item.getReserved());
    }
}
