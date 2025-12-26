package com.example.ecommerce.api;

import com.example.ecommerce.order.repo.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class OrderControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired OrderRepository orderRepository;

    @BeforeEach
    void setup() {
        orderRepository.deleteAll();
    }

    @Test
    void submitOrder_returnsCreated_withTotalsAndStatus() throws Exception {
        String body = """
                {
                  "customerId": "cust-1",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 2, "unitPrice": 10.50 },
                    { "itemId": "ITEM-2", "quantity": 1, "unitPrice": 5.00 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", not(blankString())))
                .andExpect(jsonPath("$.customerId", is("cust-1")))
                .andExpect(jsonPath("$.subtotal", is(26.00)))
                .andExpect(jsonPath("$.tax", notNullValue()))
                .andExpect(jsonPath("$.total", greaterThan(0.0)))
                .andExpect(jsonPath("$.status", is("PLACED")))
                .andExpect(jsonPath("$.createdAt", notNullValue()));
    }

    @Test
    void cancelOrder_isIdempotent_andReturnsCancelled() throws Exception {
        String body = """
                {
                  "customerId": "cust-1",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 1.00 }
                  ]
                }
                """;

        String json = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String id = json.replaceAll("(?s).*\\\"id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\".*", "$1");

        mockMvc.perform(post("/api/orders/" + id + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(id)))
                .andExpect(jsonPath("$.status", is("CANCELLED")));

        mockMvc.perform(post("/api/orders/" + id + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")));
    }

    @Test
    void submitOrder_missingCustomer_returns400() throws Exception {
        String body = """
                { "items": [ { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 1.00 } ] }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("VALIDATION_ERROR")));
    }

    @Test
    void submitOrder_negativeUnitPrice_returns400() throws Exception {
        String body = """
                {
                  "customerId": "cust-1",
                  "items": [ { "itemId": "ITEM-1", "quantity": 1, "unitPrice": -1.00 } ]
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("VALIDATION_ERROR")));
    }

    @Test
    void fetchOrder_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/api/orders/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is("NOT_FOUND")));
    }
}
