package com.example.ecommerce.api;

import com.example.ecommerce.cart.repo.CartRepository;
import com.example.ecommerce.order.repo.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CartControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CartRepository cartRepository;
    @Autowired private OrderRepository orderRepository;

    @BeforeEach
    void reset() {
        cartRepository.deleteAll();
        orderRepository.deleteAll();
    }

    @Test
    void checkout_returnsOrderWithPricingBreakdown() throws Exception {
        String customerId = "cust-200";

        mockMvc.perform(post("/api/carts/" + customerId + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "itemId": "ITEM-1", "quantity": 2, "unitPrice": 10.00 }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/carts/" + customerId + "/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "itemId": "ITEM-2", "quantity": 4, "unitPrice": 5.50 }
                                """))
                .andExpect(status().isCreated());

        var result = mockMvc.perform(post("/api/carts/" + customerId + "/checkout"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId", is(customerId)))
                .andExpect(jsonPath("$.subtotal", is(42.00)))
                .andExpect(jsonPath("$.tax", is(3.47)))
                .andExpect(jsonPath("$.total", is(45.47)))
                .andReturn();

        mockMvc.perform(get("/api/carts/" + customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));

        String response = result.getResponse().getContentAsString();
        String orderId = response.replaceAll("(?s).*\"id\"\\s*:\\s*\"([^\"]+)\".*", "$1");
        mockMvc.perform(get("/api/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtotal", is(42.00)))
                .andExpect(jsonPath("$.tax", is(3.47)))
                .andExpect(jsonPath("$.total", is(45.47)));
    }

    @Test
    void checkout_emptyCart_returns400() throws Exception {
        mockMvc.perform(post("/api/carts/cust-empty/checkout"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("BAD_REQUEST")));
    }

    @Test
    void addItem_malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/carts/cust-1/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ not json }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("MALFORMED_JSON")));
    }
}
