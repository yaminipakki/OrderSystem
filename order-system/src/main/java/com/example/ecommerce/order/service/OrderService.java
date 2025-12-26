
package com.example.ecommerce.order.service;

import com.example.ecommerce.exception.BadRequestException;
import com.example.ecommerce.exception.NotFoundException;
import com.example.ecommerce.promo.service.PromotionService;
import com.example.ecommerce.inventory.service.InventoryService;
import com.example.ecommerce.order.dto.CreateOrderRequest;
import com.example.ecommerce.order.model.Order;
import com.example.ecommerce.order.model.OrderItem;
import com.example.ecommerce.order.model.OrderStatus;
import com.example.ecommerce.order.repo.OrderRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository repository;
    private final InventoryService inventoryService;
    private final PromotionService promotionService;
    private final BigDecimal taxRate;
    private final Clock clock;

    public OrderService(OrderRepository repository,
                        InventoryService inventoryService,
                        PromotionService promotionService,
                        @Value("${order.tax.rate:0.0}") BigDecimal taxRate,
                        Clock clock) {
        this.repository = repository;
        this.inventoryService = inventoryService;
        this.promotionService = promotionService;
        this.taxRate = taxRate == null ? BigDecimal.ZERO : taxRate;
        this.clock = clock;
    }

    public Order submit(CreateOrderRequest request) {
        if (request == null) throw new BadRequestException("Request body is required");
        if (request.getCustomerId() == null || request.getCustomerId().isBlank()) {
            throw new BadRequestException("customerId is required");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BadRequestException("items must not be empty");
        }

        request.getItems().forEach(i ->
                inventoryService.reserve(i.getItemId(), i.getQuantity())
        );

        List<OrderItem> items = request.getItems().stream()
                .map(i -> new OrderItem(i.getItemId(), i.getQuantity(), requiredPrice(i.getUnitPrice())))
                .toList();

        BigDecimal subtotal = items.stream()
                .map(i -> i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal discount = promotionService.discountFor(request.getCouponCode(), items, subtotal)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal taxableSubtotal = subtotal.subtract(discount)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal tax = taxableSubtotal.multiply(taxRate)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal total = taxableSubtotal.add(tax)
                .setScale(2, RoundingMode.HALF_UP);

        Order order = new Order(
                UUID.randomUUID().toString(),
                request.getCustomerId(),
                items,
                subtotal,
                discount,
                taxableSubtotal,
                tax,
                total,
                clock.instant(),
                OrderStatus.PLACED
        );

        return repository.save(order);
    }

    public Order get(String orderId) {
        if (orderId == null || orderId.isBlank()) {
            throw new BadRequestException("orderId must not be blank");
        }
        return repository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found: " + orderId));
    }

    public Order cancel(String orderId) {
        Order order = get(orderId);

        if (order.getStatus() == OrderStatus.CANCELLED) {
            return order;
        }

        if (order.getStatus() == OrderStatus.EXPIRED) {
            throw new BadRequestException("Cannot cancel an expired order");
        }

        order.getItems().forEach(i -> inventoryService.release(i.getItemId(), i.getQuantity()));

        order.setStatus(OrderStatus.CANCELLED);
        repository.save(order);
        return order;
    }

    private BigDecimal requiredPrice(BigDecimal p) {
        if (p == null) throw new BadRequestException("unitPrice is required");
        if (p.signum() < 0) throw new BadRequestException("unitPrice must be >= 0");
        return p;
    }
}
