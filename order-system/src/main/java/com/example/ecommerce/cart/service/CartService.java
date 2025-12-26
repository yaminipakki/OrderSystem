package com.example.ecommerce.cart.service;

import com.example.ecommerce.cart.dto.AddCartItemRequest;
import com.example.ecommerce.cart.dto.UpdateCartItemRequest;
import com.example.ecommerce.cart.model.Cart;
import com.example.ecommerce.cart.model.CartItem;
import com.example.ecommerce.cart.repo.CartRepository;
import com.example.ecommerce.order.dto.CreateOrderItemRequest;
import com.example.ecommerce.order.dto.CreateOrderRequest;
import com.example.ecommerce.exception.BadRequestException;
import com.example.ecommerce.exception.NotFoundException;
import com.example.ecommerce.order.model.Order;
import com.example.ecommerce.order.service.OrderService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final OrderService orderService;

    public CartService(CartRepository cartRepository, OrderService orderService) {
        this.cartRepository = cartRepository;
        this.orderService = orderService;
    }

    public Cart getCart(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            throw new BadRequestException("customerId must not be blank");
        }
        return cartRepository.getOrCreate(customerId);
    }

    public Cart addItem(String customerId, AddCartItemRequest request) {
        if (request == null) throw new BadRequestException("Request body is required");

        Cart cart = getCart(customerId);

        CartItem existing = cart.getItem(request.getItemId());
        if (existing != null) {
            existing.setUnitPrice(request.getUnitPrice());
            existing.setQuantity(existing.getQuantity() + request.getQuantity());
            cart.updateModifiedTimestamp();
            return cart;
        }

        cart.upsertItem(new CartItem(request.getItemId(), request.getQuantity(), request.getUnitPrice()));
        return cart;
    }

    public Cart updateQuantity(String customerId, String itemId, UpdateCartItemRequest request) {
        if (itemId == null || itemId.isBlank()) throw new BadRequestException("itemId must not be blank");
        if (request == null) throw new BadRequestException("Request body is required");

        Cart cart = getCart(customerId);
        CartItem item = cart.getItem(itemId);
        if (item == null) {
            throw new NotFoundException("Cart item not found: " + itemId);
        }

        item.setQuantity(request.getQuantity());
        cart.updateModifiedTimestamp();
        return cart;
    }

    public Cart removeItem(String customerId, String itemId) {
        if (itemId == null || itemId.isBlank()) throw new BadRequestException("itemId must not be blank");

        Cart cart = getCart(customerId);
        boolean removed = cart.removeItem(itemId);
        if (!removed) {
            throw new NotFoundException("Cart item not found: " + itemId);
        }
        return cart;
    }

    public Order checkout(String customerId, String couponCode) {
        Cart cart = getCart(customerId);
        if (cart.isEmpty()) {
            throw new BadRequestException("Cart is empty. Add at least one item before checkout.");
        }

        List<CreateOrderItemRequest> items = cart.getItems().stream()
                .map(ci -> new CreateOrderItemRequest(ci.getItemId(), ci.getQuantity(), ci.getUnitPrice()))
                .toList();

        CreateOrderRequest orderRequest = new CreateOrderRequest(customerId, items, couponCode);

        Order created = orderService.submit(orderRequest);

        cart.clear();

        return created;
    }
}
