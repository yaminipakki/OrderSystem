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
class OrderHistoryFilteringTest {

    @Autowired MockMvc mockMvc;
    @Autowired OrderRepository orderRepository;

    @BeforeEach
    void setup() {
        orderRepository.deleteAll();
    }

    @Test
    void filterByStatus_returnsOnlyCancelled() throws Exception {
        String order = """
                { "customerId": "cust-1", "items": [ { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 1.00 } ] }
                """;
        String json = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(order))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String id = json.replaceAll("(?s).*\\\"id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\".*", "$1");

        mockMvc.perform(post("/api/orders/" + id + "/cancel"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/customers/cust-1/orders?status=CANCELLED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders", hasSize(1)))
                .andExpect(jsonPath("$.orders[0].status", is("CANCELLED")));

        mockMvc.perform(get("/api/customers/cust-1/orders?status=PLACED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders", hasSize(0)));
    }

    @Test
    void invalidStatus_returns400() throws Exception {
        mockMvc.perform(get("/api/customers/cust-1/orders?status=NOT_A_REAL_STATUS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("BAD_REQUEST")));
    }

    @Test
    void invalidDateRange_returns400() throws Exception {
        mockMvc.perform(get("/api/customers/cust-1/orders?from=2025-12-31&to=2025-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("BAD_REQUEST")));
    }

    @Test
    void pagination_hasMore_trueWhenMoreResultsExist() throws Exception {
        String order = """
                { "customerId": "cust-1", "items": [ { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 1.00 } ] }
                """;
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(order))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(order))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(order))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/customers/cust-1/orders?limit=2&offset=0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.returnedCount", is(2)))
                .andExpect(jsonPath("$.totalMatched", is(3)))
                .andExpect(jsonPath("$.hasMore", is(true)));
    }
}
