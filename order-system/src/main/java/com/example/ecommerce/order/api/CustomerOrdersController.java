package com.example.ecommerce.order.api;

import com.example.ecommerce.exception.BadRequestException;
import com.example.ecommerce.order.dto.OrderHistoryResponse;
import com.example.ecommerce.order.dto.OrderResponse;
import com.example.ecommerce.order.model.OrderStatus;
import com.example.ecommerce.order.repo.OrderRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerOrdersController {

    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 200;

    private final OrderRepository orderRepository;

    public CustomerOrdersController(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @GetMapping("/{customerId}/orders")
    public ResponseEntity<OrderHistoryResponse> getCustomerOrders(
            @PathVariable String customerId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false, defaultValue = "0") int offset,
            @RequestParam(required = false) Integer limit
    ) {
        if (customerId == null || customerId.isBlank()) {
            throw new BadRequestException("customerId must not be blank");
        }
        if (offset < 0) {
            throw new BadRequestException("offset must be >= 0");
        }

        int effectiveLimit = limit == null ? DEFAULT_LIMIT : limit;
        if (effectiveLimit < 0) throw new BadRequestException("limit must be >= 0");
        if (effectiveLimit > MAX_LIMIT) effectiveLimit = MAX_LIMIT;

        OrderStatus statusFilter = parseStatus(status);
        Instant fromInclusive = parseFrom(from);
        Instant toExclusive = parseToExclusive(to);

        if (fromInclusive != null && toExclusive != null && !fromInclusive.isBefore(toExclusive)) {
            throw new BadRequestException("Invalid date range: 'from' must be before 'to'");
        }

        var result = orderRepository.query(customerId, statusFilter, fromInclusive, toExclusive, offset, effectiveLimit);

        List<OrderResponse> orders = result.orders().stream().map(OrderResponse::from).toList();
        boolean hasMore = (long) offset + orders.size() < result.totalMatched();

        OrderHistoryResponse response = new OrderHistoryResponse(
                customerId,
                offset,
                effectiveLimit,
                orders.size(),
                result.totalMatched(),
                hasMore,
                orders
        );
        return ResponseEntity.ok(response);
    }

    private OrderStatus parseStatus(String status) {
        if (status == null || status.isBlank()) return null;
        try {
            return OrderStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid status: " + status);
        }
    }

    private Instant parseFrom(String from) {
        if (from == null || from.isBlank()) return null;
        String v = from.trim();
        try {
            if (looksLikeIsoInstant(v)) return Instant.parse(v);
            LocalDate d = LocalDate.parse(v);
            return d.atStartOfDay(ZoneOffset.UTC).toInstant();
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("Invalid 'from' date: " + from);
        }
    }

    private Instant parseToExclusive(String to) {
        if (to == null || to.isBlank()) return null;
        String v = to.trim();
        try {
            if (looksLikeIsoInstant(v)) {
                // For ISO instants, treat 'to' as exclusive to keep semantics consistent
                return Instant.parse(v);
            }
            LocalDate d = LocalDate.parse(v);
            return d.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("Invalid 'to' date: " + to);
        }
    }

    private boolean looksLikeIsoInstant(String v) {
        return v.contains("T") && (v.endsWith("Z") || v.contains("+"));
    }
}
