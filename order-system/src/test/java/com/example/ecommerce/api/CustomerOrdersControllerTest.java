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
class CustomerOrdersControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired OrderRepository orderRepository;

    @BeforeEach
    void setup() {
        orderRepository.deleteAll();
    }

    @Test
    void history_returnsOrdersForCustomer_withMetadata() throws Exception {
        String order1 = """
                { "customerId": "cust-1", "items": [ { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 1.00 } ] }
                """;
        String order2 = """
                { "customerId": "cust-1", "items": [ { "itemId": "ITEM-2", "quantity": 1, "unitPrice": 2.00 } ] }
                """;
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(order1))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(order2))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/customers/cust-1/orders?limit=10&offset=0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId", is("cust-1")))
                .andExpect(jsonPath("$.returnedCount", is(2)))
                .andExpect(jsonPath("$.totalMatched", is(2)))
                .andExpect(jsonPath("$.hasMore", is(false)))
                .andExpect(jsonPath("$.orders", hasSize(2)))
                .andExpect(jsonPath("$.orders[0].customerId", is("cust-1")))
                .andExpect(jsonPath("$.orders[1].customerId", is("cust-1")));
    }

    @Test
    void history_blankCustomerId_returns400() throws Exception {
        mockMvc.perform(get("/api/customers/ /orders"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("BAD_REQUEST")));
    }
}
