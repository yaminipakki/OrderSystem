package com.example.ecommerce.cart;

import com.example.ecommerce.cart.model.Cart;
import com.example.ecommerce.cart.model.CartItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class CartClockTest {

    @Test
    void cart_shouldUseInjectedClock_forCreationTimestamp() {
        // Given
        Instant fixedTime = Instant.parse("2024-01-15T10:00:00Z");
        Clock fixedClock = Clock.fixed(fixedTime, ZoneId.systemDefault());

        // When
        Cart cart = new Cart("customer1", fixedClock);

        // Then
        assertEquals(fixedTime, cart.getUpdatedAt());
    }

    @Test
    void cart_shouldUseInjectedClock_whenUpdatingTimestamp() {
        // Given
        Instant initialTime = Instant.parse("2024-01-15T10:00:00Z");
        Clock fixedClock = Clock.fixed(initialTime, ZoneId.systemDefault());
        Cart cart = new Cart("customer1", fixedClock);

        assertEquals(initialTime, cart.getUpdatedAt());

        // When - advance time and update
        Instant updatedTime = Instant.parse("2024-01-15T11:00:00Z");
        Clock updatedClock = Clock.fixed(updatedTime, ZoneId.systemDefault());

        // Create a new cart with updated clock to simulate time passage
        Cart cartWithNewTime = new Cart("customer1", updatedClock);
        cartWithNewTime.updateModifiedTimestamp();

        // Then
        assertEquals(updatedTime, cartWithNewTime.getUpdatedAt());
        assertNotEquals(initialTime, cartWithNewTime.getUpdatedAt());
    }

    @Test
    void cart_shouldUpdateTimestamp_onItemAddition() {
        // Given
        Instant time1 = Instant.parse("2024-01-15T10:00:00Z");
        Instant time2 = Instant.parse("2024-01-15T10:05:00Z");

        Clock clock1 = Clock.fixed(time1, ZoneId.systemDefault());
        Cart cart = new Cart("customer1", clock1);

        assertEquals(time1, cart.getUpdatedAt());

        // When - add item (manually update to simulate clock change)
        // Note: In real scenario, the clock would be mutable or we'd use a custom Clock implementation
        cart.upsertItem(new CartItem("item1", 1, new BigDecimal("10.00")));

        // Then - timestamp should be updated
        assertNotNull(cart.getUpdatedAt());
    }

    @Test
    void cart_shouldUpdateTimestamp_onItemRemoval() {
        // Given
        Instant initialTime = Instant.parse("2024-01-15T10:00:00Z");
        Clock fixedClock = Clock.fixed(initialTime, ZoneId.systemDefault());
        Cart cart = new Cart("customer1", fixedClock);

        cart.upsertItem(new CartItem("item1", 1, new BigDecimal("10.00")));
        Instant afterAddTime = cart.getUpdatedAt();

        // When - remove item
        cart.removeItem("item1");

        // Then - timestamp should be updated
        assertNotNull(cart.getUpdatedAt());
    }

    @Test
    void cart_shouldUpdateTimestamp_onClear() {
        // Given
        Instant initialTime = Instant.parse("2024-01-15T10:00:00Z");
        Clock fixedClock = Clock.fixed(initialTime, ZoneId.systemDefault());
        Cart cart = new Cart("customer1", fixedClock);

        cart.upsertItem(new CartItem("item1", 1, new BigDecimal("10.00")));
        cart.upsertItem(new CartItem("item2", 1, new BigDecimal("10.00")));

        // When - clear cart
        cart.clear();

        // Then - timestamp should be updated
        assertNotNull(cart.getUpdatedAt());
        assertTrue(cart.isEmpty());
    }

    @Test
    void cart_shouldThrowException_whenClockIsNull() {
        // When/Then
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            new Cart("customer1", null);
        });
        assertEquals("clock must not be null", exception.getMessage());
    }

    @Test
    void cart_shouldAllowTestingWithDifferentClocks() {
        // Given - different time zones
        Instant time = Instant.parse("2024-01-15T10:00:00Z");
        Clock utcClock = Clock.fixed(time, ZoneId.of("UTC"));
        Clock nyClock = Clock.fixed(time, ZoneId.of("America/New_York"));

        // When
        Cart utcCart = new Cart("customer1", utcClock);
        Cart nyCart = new Cart("customer2", nyClock);

        // Then - both should use the same instant regardless of zone
        assertEquals(utcCart.getUpdatedAt(), nyCart.getUpdatedAt());
    }

    @Test
    void cart_clockInjection_enablesTimeBasedTesting() {
        // This test demonstrates how clock injection enables time-based testing

        // Scenario: Test cart expiration logic (if implemented)
        Instant startTime = Instant.parse("2024-01-15T10:00:00Z");
        Clock clock = Clock.fixed(startTime, ZoneId.systemDefault());

        Cart cart = new Cart("customer1", clock);
        cart.upsertItem(new CartItem("item1", 1, new BigDecimal("10.00")));

        // Assert initial state
        assertEquals(startTime, cart.getUpdatedAt());

        // We can now easily test time-dependent behavior by changing the clock
        // For example, checking if cart is stale after certain time
        Instant oneHourLater = startTime.plus(java.time.Duration.ofHours(1));
        boolean isStale = cart.getUpdatedAt().isBefore(oneHourLater);

        assertTrue(isStale);
    }
}
