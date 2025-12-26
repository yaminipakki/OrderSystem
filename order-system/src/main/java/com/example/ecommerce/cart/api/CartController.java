package com.example.ecommerce.cart.api;

import com.example.ecommerce.cart.dto.AddCartItemRequest;
import com.example.ecommerce.cart.dto.CartResponse;
import com.example.ecommerce.cart.dto.UpdateCartItemRequest;
import com.example.ecommerce.cart.service.CartService;
import com.example.ecommerce.order.dto.OrderResponse;
import com.example.ecommerce.order.model.Order;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/carts/{customerId}")
public class CartController {

    private final CartService service;

    public CartController(CartService service) {
        this.service = service;
    }

    @GetMapping
    public CartResponse getCart(@PathVariable("customerId") String customerId) {
        return CartResponse.from(service.getCart(customerId));
    }

    @PostMapping("/items")
    @ResponseStatus(HttpStatus.CREATED)
    public CartResponse addItem(@PathVariable("customerId") String customerId, @Valid @RequestBody AddCartItemRequest request) {
        return CartResponse.from(service.addItem(customerId, request));
    }

    @PatchMapping("/items/{itemId}")
    public CartResponse updateQuantity(@PathVariable("customerId") String customerId,
                                       @PathVariable("itemId") String itemId,
                                       @Valid @RequestBody UpdateCartItemRequest request) {
        return CartResponse.from(service.updateQuantity(customerId, itemId, request));
    }

    @DeleteMapping("/items/{itemId}")
    public CartResponse removeItem(@PathVariable("customerId") String customerId, @PathVariable("itemId") String itemId) {
        return CartResponse.from(service.removeItem(customerId, itemId));
    }

    @PostMapping("/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(@PathVariable("customerId") String customerId,
                                  @RequestParam(value = "couponCode", required = false) String couponCode) {
        Order created = service.checkout(customerId, couponCode);
        return OrderResponse.from(created);
    }
}
