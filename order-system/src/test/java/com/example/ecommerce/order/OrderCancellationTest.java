package com.example.ecommerce.order;

import com.example.ecommerce.exception.BadRequestException;
import com.example.ecommerce.inventory.model.InventoryItem;
import com.example.ecommerce.inventory.repo.InventoryRepository;
import com.example.ecommerce.inventory.service.InventoryService;
import com.example.ecommerce.order.dto.CreateOrderItemRequest;
import com.example.ecommerce.order.dto.CreateOrderRequest;
import com.example.ecommerce.order.model.Order;
import com.example.ecommerce.order.model.OrderStatus;
import com.example.ecommerce.order.repo.OrderRepository;
import com.example.ecommerce.order.service.OrderService;
import com.example.ecommerce.promo.repo.PromotionRepository;
import com.example.ecommerce.promo.service.PromotionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrderCancellationTest {

    private OrderService orderService;
    private InventoryService inventoryService;
    private InventoryRepository inventoryRepository;
    private OrderRepository orderRepository;

    @BeforeEach
    void setUp() {
        inventoryRepository = new InventoryRepository();
        inventoryService = new InventoryService(inventoryRepository);
        orderRepository = new OrderRepository();
        PromotionRepository promotionRepository = new PromotionRepository();
        PromotionService promotionService = new PromotionService(promotionRepository);
        orderService = new OrderService(orderRepository, inventoryService, promotionService,
                new BigDecimal("0.0825"), Clock.systemDefaultZone());

        // Setup initial inventory
        inventoryService.addStock("item1", 100);
        inventoryService.addStock("item2", 50);
    }

    @Test
    void cancel_shouldThrowException_whenOrderIsExpired() {
        // Given - create and place an order
        CreateOrderRequest request = new CreateOrderRequest(
                "customer1",
                List.of(new CreateOrderItemRequest("item1", 10, new BigDecimal("10.00"))),
                null
        );
        Order order = orderService.submit(request);

        // Manually expire the order
        order.setStatus(OrderStatus.EXPIRED);
        orderRepository.save(order);

        // When/Then - trying to cancel an expired order should throw exception
        BadRequestException exception = assertThrows(BadRequestException.class, () -> {
            orderService.cancel(order.getId());
        });
        assertEquals("Cannot cancel an expired order", exception.getMessage());
    }

    @Test
    void cancel_shouldNotReleaseInventoryTwice_whenOrderIsExpired() {
        // Given - create and place an order
        CreateOrderRequest request = new CreateOrderRequest(
                "customer1",
                List.of(new CreateOrderItemRequest("item1", 10, new BigDecimal("10.00"))),
                null
        );
        Order order = orderService.submit(request);

        // Verify inventory was reserved
        InventoryItem item = inventoryRepository.findByItemId("item1").orElse(null);
        assertNotNull(item);
        assertEquals(90, item.getAvailable());
        assertEquals(10, item.getReserved());

        // Manually expire the order and release inventory (simulating expiration service)
        order.setStatus(OrderStatus.EXPIRED);
        inventoryService.release("item1", 10);
        orderRepository.save(order);

        // Verify inventory was released
        assertEquals(100, item.getAvailable());
        assertEquals(0, item.getReserved());

        // When/Then - trying to cancel should fail and NOT release inventory again
        assertThrows(BadRequestException.class, () -> {
            orderService.cancel(order.getId());
        });

        // Verify inventory was NOT released twice
        assertEquals(100, item.getAvailable());
        assertEquals(0, item.getReserved());
    }

    @Test
    void cancel_shouldBeIdempotent_whenOrderIsAlreadyCancelled() {
        // Given - create and place an order
        CreateOrderRequest request = new CreateOrderRequest(
                "customer1",
                List.of(new CreateOrderItemRequest("item1", 10, new BigDecimal("10.00"))),
                null
        );
        Order order = orderService.submit(request);

        // Cancel the order once
        Order cancelled = orderService.cancel(order.getId());
        assertEquals(OrderStatus.CANCELLED, cancelled.getStatus());

        // When - cancel again
        Order cancelledAgain = orderService.cancel(order.getId());

        // Then - should return same order without error
        assertEquals(OrderStatus.CANCELLED, cancelledAgain.getStatus());
        assertEquals(cancelled.getId(), cancelledAgain.getId());

        // Verify inventory was only released once
        InventoryItem item = inventoryRepository.findByItemId("item1").orElse(null);
        assertNotNull(item);
        assertEquals(100, item.getAvailable());
        assertEquals(0, item.getReserved());
    }

    @Test
    void cancel_shouldReleaseInventory_whenOrderIsPlaced() {
        // Given - create and place an order
        CreateOrderRequest request = new CreateOrderRequest(
                "customer1",
                List.of(
                        new CreateOrderItemRequest("item1", 10, new BigDecimal("10.00")),
                        new CreateOrderItemRequest("item2", 5, new BigDecimal("20.00"))
                ),
                null
        );
        Order order = orderService.submit(request);

        // Verify inventory was reserved
        InventoryItem item1 = inventoryRepository.findByItemId("item1").orElse(null);
        InventoryItem item2 = inventoryRepository.findByItemId("item2").orElse(null);
        assertNotNull(item1);
        assertNotNull(item2);
        assertEquals(90, item1.getAvailable());
        assertEquals(10, item1.getReserved());
        assertEquals(45, item2.getAvailable());
        assertEquals(5, item2.getReserved());

        // When - cancel the order
        Order cancelled = orderService.cancel(order.getId());

        // Then - inventory should be released
        assertEquals(OrderStatus.CANCELLED, cancelled.getStatus());
        assertEquals(100, item1.getAvailable());
        assertEquals(0, item1.getReserved());
        assertEquals(50, item2.getAvailable());
        assertEquals(0, item2.getReserved());
    }

    @Test
    void cancel_shouldUpdateOrderStatus_whenOrderIsPlaced() {
        // Given
        CreateOrderRequest request = new CreateOrderRequest(
                "customer1",
                List.of(new CreateOrderItemRequest("item1", 10, new BigDecimal("10.00"))),
                null
        );
        Order order = orderService.submit(request);
        assertEquals(OrderStatus.PLACED, order.getStatus());

        // When
        Order cancelled = orderService.cancel(order.getId());

        // Then
        assertEquals(OrderStatus.CANCELLED, cancelled.getStatus());

        // Verify it's persisted
        Order retrieved = orderService.get(order.getId());
        assertEquals(OrderStatus.CANCELLED, retrieved.getStatus());
    }

    @Test
    void cancel_shouldPreventDoubleInventoryRelease_withMultipleItems() {
        // Given - create order with multiple items
        CreateOrderRequest request = new CreateOrderRequest(
                "customer1",
                List.of(
                        new CreateOrderItemRequest("item1", 20, new BigDecimal("10.00")),
                        new CreateOrderItemRequest("item2", 15, new BigDecimal("20.00"))
                ),
                null
        );
        Order order = orderService.submit(request);

        // Manually expire and release
        order.setStatus(OrderStatus.EXPIRED);
        inventoryService.release("item1", 20);
        inventoryService.release("item2", 15);
        orderRepository.save(order);

        InventoryItem item1 = inventoryRepository.findByItemId("item1").orElse(null);
        InventoryItem item2 = inventoryRepository.findByItemId("item2").orElse(null);
        assertEquals(100, item1.getAvailable());
        assertEquals(50, item2.getAvailable());

        // When/Then - attempt to cancel should fail
        assertThrows(BadRequestException.class, () -> {
            orderService.cancel(order.getId());
        });

        // Verify no double release occurred
        assertEquals(100, item1.getAvailable());
        assertEquals(50, item2.getAvailable());
    }
}
