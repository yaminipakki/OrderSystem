package com.example.ecommerce.order.repo;

import com.example.ecommerce.order.model.Order;
import com.example.ecommerce.order.model.OrderStatus;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class OrderRepository {

    private final Map<String, Order> ordersById = new ConcurrentHashMap<>();

    public Order save(Order order) {
        ordersById.put(order.getId(), order);
        return order;
    }

    public Optional<Order> findById(String orderId) {
        return Optional.ofNullable(ordersById.get(orderId));
    }

    public List<Order> findByCustomerId(String customerId) {
        return query(customerId, null, null, null, 0, Integer.MAX_VALUE).orders();
    }

    public List<Order> findAllByStatus(OrderStatus status) {
        return ordersById.values().stream()
                .filter(o -> o.getStatus() == status)
                .sorted(Comparator.comparing(Order::getCreatedAt).reversed().thenComparing(Order::getId))
                .toList();
    }

    public QueryResult query(String customerId,
                             OrderStatus status,
                             Instant fromInclusive,
                             Instant toExclusive,
                             int offset,
                             int limit) {

        var base = ordersById.values().stream()
                .filter(o -> o.getCustomerId().equals(customerId))
                .filter(o -> status == null || o.getStatus() == status)
                .filter(o -> fromInclusive == null || !o.getCreatedAt().isBefore(fromInclusive))
                .filter(o -> toExclusive == null || o.getCreatedAt().isBefore(toExclusive))
                .sorted(Comparator.comparing(Order::getCreatedAt).reversed().thenComparing(Order::getId))
                .toList();

        long total = base.size();

        int safeOffset = Math.max(0, offset);
        int safeLimit = Math.max(0, limit);

        int fromIdx = Math.min(safeOffset, base.size());
        int toIdx = Math.min(fromIdx + safeLimit, base.size());

        List<Order> page = base.subList(fromIdx, toIdx);
        return new QueryResult(page, total);
    }

    public void deleteAll() {
        ordersById.clear();
    }

    public record QueryResult(List<Order> orders, long totalMatched) {}
}
