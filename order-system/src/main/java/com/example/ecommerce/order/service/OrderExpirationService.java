package com.example.ecommerce.order.service;

import com.example.ecommerce.inventory.service.InventoryService;
import com.example.ecommerce.order.config.ExpirationConfig;
import com.example.ecommerce.order.model.Order;
import com.example.ecommerce.order.model.OrderStatus;
import com.example.ecommerce.order.repo.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class OrderExpirationService {

    private static final Logger log = LoggerFactory.getLogger(OrderExpirationService.class);

    private final OrderRepository orderRepository;
    private final InventoryService inventoryService;
    private final ExpirationConfig expirationConfig;
    private final Clock clock;

    public OrderExpirationService(OrderRepository orderRepository,
                                  InventoryService inventoryService,
                                  ExpirationConfig expirationConfig,
                                  Clock clock) {
        this.orderRepository = orderRepository;
        this.inventoryService = inventoryService;
        this.expirationConfig = expirationConfig;
        this.clock = clock;
    }

    public boolean isEligibleForExpiration(Order order) {
        if (order.getStatus() != OrderStatus.PLACED) {
            return false;
        }

        Instant now = clock.instant();
        Instant expirationThreshold = order.getCreatedAt().plus(expirationConfig.getTimeout());
        return now.isAfter(expirationThreshold) || now.equals(expirationThreshold);
    }


    public boolean expireOrder(Order order) {
        if (order.getStatus() == OrderStatus.EXPIRED) {
            return false;
        }

        if (order.getStatus() == OrderStatus.CANCELLED) {
            return false;
        }

        if (!isEligibleForExpiration(order)) {
            return false;
        }

        order.getItems().forEach(item -> {
            try {
                inventoryService.release(item.getItemId(), item.getQuantity());
                log.debug("Released inventory for item {} (qty: {}) from expired order {}",
                    item.getItemId(), item.getQuantity(), order.getId());
            } catch (Exception e) {
                log.error("Failed to release inventory for item {} from order {}: {}",
                    item.getItemId(), order.getId(), e.getMessage(), e);
            }
        });

        order.setStatus(OrderStatus.EXPIRED);
        orderRepository.save(order);

        log.info("Expired order {} for customer {} (created: {}, total: {})",
            order.getId(), order.getCustomerId(), order.getCreatedAt(), order.getTotal());

        return true;
    }


    public int expireEligibleOrders() {
        log.debug("Starting order expiration check");

        List<Order> placedOrders = orderRepository.findAllByStatus(OrderStatus.PLACED);

        int expiredCount = 0;
        for (Order order : placedOrders) {
            if (expireOrder(order)) {
                expiredCount++;
            }
        }

        if (expiredCount > 0) {
            log.info("Expired {} order(s)", expiredCount);
        } else {
            log.debug("No orders to expire");
        }

        return expiredCount;
    }
}
