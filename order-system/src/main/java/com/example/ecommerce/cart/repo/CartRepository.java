package com.example.ecommerce.cart.repo;

import com.example.ecommerce.cart.model.Cart;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class CartRepository {

    private final Map<String, Cart> cartsByCustomerId = new ConcurrentHashMap<>();
    private final Clock clock;

    public CartRepository(Clock clock) {
        this.clock = clock;
    }

    public Cart getOrCreate(String customerId) {
        return cartsByCustomerId.computeIfAbsent(customerId, id -> new Cart(id, clock));
    }

    public Optional<Cart> findByCustomerId(String customerId) {
        return Optional.ofNullable(cartsByCustomerId.get(customerId));
    }

    public void delete(String customerId) {
        cartsByCustomerId.remove(customerId);
    }

    public void deleteAll() {
        cartsByCustomerId.clear();
    }
}
