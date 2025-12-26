
package com.example.ecommerce.order.api;

import com.example.ecommerce.order.dto.CreateOrderRequest;
import com.example.ecommerce.order.dto.OrderResponse;
import com.example.ecommerce.order.model.Order;
import com.example.ecommerce.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse submit(@Valid @RequestBody CreateOrderRequest request) {
        Order created = service.submit(request);
        return OrderResponse.from(created);
    }

    @GetMapping("/{orderId}")
    public OrderResponse get(@PathVariable("orderId") String orderId) {
        return OrderResponse.from(service.get(orderId));
    }

    @PostMapping("/{orderId}/cancel")
    public OrderResponse cancel(@PathVariable("orderId") String orderId) {
        return OrderResponse.from(service.cancel(orderId));
    }
}
