package com.example.ecommerce.cart;

import com.example.ecommerce.cart.model.Cart;
import com.example.ecommerce.cart.model.CartItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CartThreadSafetyTest {

    @Test
    void cart_shouldHandleConcurrentItemAdditions() throws InterruptedException {
        // Given
        Cart cart = new Cart("customer1", Clock.systemDefaultZone());
        int threadCount = 10;
        int itemsPerThread = 100;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        // When - multiple threads add items concurrently
        for (int i = 0; i < threadCount; i++) {
            final int threadId = i;
            executor.submit(() -> {
                try {
                    for (int j = 0; j < itemsPerThread; j++) {
                        String itemId = "item_" + threadId + "_" + j;
                        cart.upsertItem(new CartItem(itemId, 1, new BigDecimal("10.00")));
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        // Wait for all threads to complete
        assertTrue(latch.await(10, TimeUnit.SECONDS));
        executor.shutdown();

        // Then - all items should be added without loss
        Collection<CartItem> items = cart.getItems();
        assertEquals(threadCount * itemsPerThread, items.size());
    }

    @Test
    void cart_shouldHandleConcurrentModificationsToSameItem() throws InterruptedException {
        // Given
        Cart cart = new Cart("customer1", Clock.systemDefaultZone());
        cart.upsertItem(new CartItem("item1", 1, new BigDecimal("10.00")));

        int threadCount = 50;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        // When - multiple threads update the same item concurrently
        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    CartItem item = cart.getItem("item1");
                    if (item != null) {
                        synchronized (item) {
                            item.setQuantity(item.getQuantity() + 1);
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        // Wait for all threads to complete
        assertTrue(latch.await(10, TimeUnit.SECONDS));
        executor.shutdown();

        // Then - the final quantity should reflect all updates
        // Note: This tests that the map itself is thread-safe
        CartItem item = cart.getItem("item1");
        assertNotNull(item);
        // With synchronization, all updates should be applied
        assertEquals(51, item.getQuantity());
    }

    @Test
    void cart_shouldHandleConcurrentAddAndRemove() throws InterruptedException {
        // Given
        Cart cart = new Cart("customer1", Clock.systemDefaultZone());
        int operationCount = 100;
        ExecutorService executor = Executors.newFixedThreadPool(20);
        CountDownLatch latch = new CountDownLatch(operationCount * 2);
        AtomicInteger addCounter = new AtomicInteger(0);
        AtomicInteger removeCounter = new AtomicInteger(0);

        // When - concurrent adds and removes
        for (int i = 0; i < operationCount; i++) {
            final int index = i;
            // Add items
            executor.submit(() -> {
                try {
                    String itemId = "item" + index;
                    cart.upsertItem(new CartItem(itemId, 1, new BigDecimal("10.00")));
                    addCounter.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });

            // Remove items
            executor.submit(() -> {
                try {
                    String itemId = "item" + index;
                    if (cart.removeItem(itemId)) {
                        removeCounter.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        // Wait for all threads to complete
        assertTrue(latch.await(10, TimeUnit.SECONDS));
        executor.shutdown();

        // Then - cart should be in a consistent state
        Collection<CartItem> items = cart.getItems();
        int expectedSize = addCounter.get() - removeCounter.get();
        assertEquals(expectedSize, items.size());
    }

    @Test
    void cart_shouldHandleConcurrentIterationAndModification() throws InterruptedException {
        // Given
        Cart cart = new Cart("customer1", Clock.systemDefaultZone());
        for (int i = 0; i < 50; i++) {
            cart.upsertItem(new CartItem("item" + i, 1, new BigDecimal("10.00")));
        }

        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch latch = new CountDownLatch(20);
        List<Exception> exceptions = new CopyOnWriteArrayList<>();

        // When - some threads iterate while others modify
        for (int i = 0; i < 10; i++) {
            // Iteration threads
            executor.submit(() -> {
                try {
                    Collection<CartItem> items = cart.getItems();
                    for (CartItem item : items) {
                        // Just access the items
                        item.getItemId();
                    }
                } catch (Exception e) {
                    exceptions.add(e);
                } finally {
                    latch.countDown();
                }
            });

            // Modification threads
            final int index = i;
            executor.submit(() -> {
                try {
                    cart.upsertItem(new CartItem("newitem" + index, 1, new BigDecimal("20.00")));
                    cart.removeItem("item" + index);
                } catch (Exception e) {
                    exceptions.add(e);
                } finally {
                    latch.countDown();
                }
            });
        }

        // Wait for all threads to complete
        assertTrue(latch.await(10, TimeUnit.SECONDS));
        executor.shutdown();

        // Then - no ConcurrentModificationException should occur
        assertTrue(exceptions.isEmpty(),
                "Expected no exceptions but got: " + exceptions);
    }

    @Test
    void cart_shouldHandleConcurrentClearOperations() throws InterruptedException {
        // Given
        Cart cart = new Cart("customer1", Clock.systemDefaultZone());
        for (int i = 0; i < 100; i++) {
            cart.upsertItem(new CartItem("item" + i, 1, new BigDecimal("10.00")));
        }

        ExecutorService executor = Executors.newFixedThreadPool(5);
        CountDownLatch latch = new CountDownLatch(10);

        // When - concurrent clears and adds
        for (int i = 0; i < 5; i++) {
            executor.submit(() -> {
                try {
                    cart.clear();
                } finally {
                    latch.countDown();
                }
            });

            final int index = i;
            executor.submit(() -> {
                try {
                    cart.upsertItem(new CartItem("newitem" + index, 1, new BigDecimal("10.00")));
                } finally {
                    latch.countDown();
                }
            });
        }

        // Wait for all threads to complete
        assertTrue(latch.await(10, TimeUnit.SECONDS));
        executor.shutdown();

        // Then - cart should be in a consistent state (no exceptions)
        assertNotNull(cart.getItems());
    }

    @Test
    void cart_shouldMaintainInsertionOrder() {
        // Given
        Cart cart = new Cart("customer1", Clock.systemDefaultZone());

        // When - add items in specific order
        cart.upsertItem(new CartItem("item3", 1, new BigDecimal("10.00")));
        cart.upsertItem(new CartItem("item1", 1, new BigDecimal("10.00")));
        cart.upsertItem(new CartItem("item2", 1, new BigDecimal("10.00")));

        // Then - items should maintain insertion order
        List<String> itemIds = cart.getItems().stream()
                .map(CartItem::getItemId)
                .toList();

        assertEquals(3, itemIds.size());
        assertEquals("item3", itemIds.get(0));
        assertEquals("item1", itemIds.get(1));
        assertEquals("item2", itemIds.get(2));
    }

    @Test
    void cart_getItems_shouldReturnSnapshot() {
        // Given
        Cart cart = new Cart("customer1", Clock.systemDefaultZone());
        cart.upsertItem(new CartItem("item1", 1, new BigDecimal("10.00")));

        // When - get items
        Collection<CartItem> items1 = cart.getItems();

        // Modify cart
        cart.upsertItem(new CartItem("item2", 1, new BigDecimal("10.00")));

        // Get items again
        Collection<CartItem> items2 = cart.getItems();

        // Then - first collection should not be affected
        assertEquals(1, items1.size());
        assertEquals(2, items2.size());
    }

    @Test
    void cart_shouldHandleHighConcurrency() throws InterruptedException {
        // Given
        Cart cart = new Cart("customer1", Clock.systemDefaultZone());
        int threadCount = 100;
        int operationsPerThread = 50;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        List<Exception> exceptions = new CopyOnWriteArrayList<>();

        // When - high concurrency mix of operations
        for (int i = 0; i < threadCount; i++) {
            final int threadId = i;
            executor.submit(() -> {
                try {
                    for (int j = 0; j < operationsPerThread; j++) {
                        String itemId = "item_" + (threadId % 20);

                        switch (j % 4) {
                            case 0 -> cart.upsertItem(new CartItem(itemId, j + 1, new BigDecimal("10.00")));
                            case 1 -> cart.getItem(itemId);
                            case 2 -> cart.removeItem(itemId);
                            case 3 -> cart.getItems();
                        }
                    }
                } catch (Exception e) {
                    exceptions.add(e);
                } finally {
                    latch.countDown();
                }
            });
        }

        // Wait for all threads to complete
        assertTrue(latch.await(30, TimeUnit.SECONDS));
        executor.shutdown();

        // Then - no exceptions should occur
        assertTrue(exceptions.isEmpty(),
                "Expected no exceptions but got: " + exceptions);

        // Cart should be in a valid state
        assertNotNull(cart.getItems());
    }
}
