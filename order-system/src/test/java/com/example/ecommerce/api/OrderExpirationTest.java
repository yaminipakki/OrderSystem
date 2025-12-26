package com.example.ecommerce.api;

import com.example.ecommerce.inventory.repo.InventoryRepository;
import com.example.ecommerce.inventory.service.InventoryService;
import com.example.ecommerce.order.config.ExpirationConfig;
import com.example.ecommerce.order.model.Order;
import com.example.ecommerce.order.model.OrderStatus;
import com.example.ecommerce.order.repo.OrderRepository;
import com.example.ecommerce.order.service.OrderExpirationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderExpirationTest {

    @Autowired MockMvc mockMvc;
    @Autowired OrderRepository orderRepository;
    @Autowired InventoryRepository inventoryRepository;
    @Autowired InventoryService inventoryService;
    @Autowired OrderExpirationService orderExpirationService;
    @Autowired ExpirationConfig expirationConfig;
    @Autowired TestClockHolder testClockHolder;

    @BeforeEach
    void setup() {
        orderRepository.deleteAll();
        // Reset clock to current time
        testClockHolder.setClock(Clock.systemUTC());
    }

    @Test
    void unpaidOrder_expiresAfterConfiguredTimeout() throws Exception {
        String body = """
                {
                  "customerId": "cust-1",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 2, "unitPrice": 10.00 }
                  ]
                }
                """;

        String json = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("PLACED")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String orderId = json.replaceAll("(?s).*\\\"id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\".*", "$1");

        Order order = orderRepository.findById(orderId).orElseThrow();
        assertThat(order.getStatus(), is(OrderStatus.PLACED));

        Instant futureTime = order.getCreatedAt().plus(expirationConfig.getTimeout()).plusSeconds(1);
        testClockHolder.setClock(Clock.fixed(futureTime, ZoneId.of("UTC")));

        int expiredCount = orderExpirationService.expireEligibleOrders();
        assertThat(expiredCount, is(1));

        Order expiredOrder = orderRepository.findById(orderId).orElseThrow();
        assertThat(expiredOrder.getStatus(), is(OrderStatus.EXPIRED));
    }

    @Test
    void cancelledOrder_doesNotExpire() throws Exception {
        String body = """
                {
                  "customerId": "cust-1",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 5.00 }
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

        String orderId = json.replaceAll("(?s).*\\\"id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\".*", "$1");

        mockMvc.perform(post("/api/orders/" + orderId + "/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")));

        Order order = orderRepository.findById(orderId).orElseThrow();

        Instant futureTime = order.getCreatedAt().plus(expirationConfig.getTimeout()).plusSeconds(1);
        testClockHolder.setClock(Clock.fixed(futureTime, ZoneId.of("UTC")));

        int expiredCount = orderExpirationService.expireEligibleOrders();
        assertThat(expiredCount, is(0));

        Order stillCancelled = orderRepository.findById(orderId).orElseThrow();
        assertThat(stillCancelled.getStatus(), is(OrderStatus.CANCELLED));
    }

    @Test
    void inventoryIsReleased_whenOrderExpires() throws Exception {
        int initialAvailable = inventoryRepository.findByItemId("ITEM-1").orElseThrow().getAvailable();

        String body = """
                {
                  "customerId": "cust-1",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 5, "unitPrice": 10.00 }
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

        String orderId = json.replaceAll("(?s).*\\\"id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\".*", "$1");

        int afterReservation = inventoryRepository.findByItemId("ITEM-1").orElseThrow().getAvailable();
        assertThat(afterReservation, is(initialAvailable - 5));

        Order order = orderRepository.findById(orderId).orElseThrow();

        Instant futureTime = order.getCreatedAt().plus(expirationConfig.getTimeout()).plusSeconds(1);
        testClockHolder.setClock(Clock.fixed(futureTime, ZoneId.of("UTC")));

        orderExpirationService.expireEligibleOrders();

        int afterExpiration = inventoryRepository.findByItemId("ITEM-1").orElseThrow().getAvailable();
        assertThat(afterExpiration, is(initialAvailable));
    }

    @Test
    void expirationIsIdempotent_multipleCallsDoNotDoubleReleaseInventory() throws Exception {
        int initialAvailable = inventoryRepository.findByItemId("ITEM-1").orElseThrow().getAvailable();

        String body = """
                {
                  "customerId": "cust-1",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 3, "unitPrice": 10.00 }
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

        String orderId = json.replaceAll("(?s).*\\\"id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\".*", "$1");

        Order order = orderRepository.findById(orderId).orElseThrow();

        Instant futureTime = order.getCreatedAt().plus(expirationConfig.getTimeout()).plusSeconds(1);
        testClockHolder.setClock(Clock.fixed(futureTime, ZoneId.of("UTC")));

        orderExpirationService.expireEligibleOrders();
        orderExpirationService.expireEligibleOrders();
        orderExpirationService.expireEligibleOrders();

        int afterExpiration = inventoryRepository.findByItemId("ITEM-1").orElseThrow().getAvailable();
        assertThat(afterExpiration, is(initialAvailable));

        Order expiredOrder = orderRepository.findById(orderId).orElseThrow();
        assertThat(expiredOrder.getStatus(), is(OrderStatus.EXPIRED));
    }

    @Test
    void expiredOrders_appearInOrderHistory_withExpiredStatus() throws Exception {
        String body = """
                {
                  "customerId": "cust-1",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 10.00 }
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

        String orderId = json.replaceAll("(?s).*\\\"id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\".*", "$1");

        Order order = orderRepository.findById(orderId).orElseThrow();

        Instant futureTime = order.getCreatedAt().plus(expirationConfig.getTimeout()).plusSeconds(1);
        testClockHolder.setClock(Clock.fixed(futureTime, ZoneId.of("UTC")));

        orderExpirationService.expireEligibleOrders();

        mockMvc.perform(get("/api/customers/cust-1/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders", hasSize(1)))
                .andExpect(jsonPath("$.orders[0].id", is(orderId)))
                .andExpect(jsonPath("$.orders[0].status", is("EXPIRED")));
    }

    @Test
    void orderHistory_canFilterByExpiredStatus() throws Exception {
        Instant startTime = Instant.parse("2025-01-01T10:00:00Z");
        testClockHolder.setClock(Clock.fixed(startTime, ZoneId.of("UTC")));

        String body = """
                {
                  "customerId": "cust-1",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 10.00 }
                  ]
                }
                """;

        String json1 = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String orderId1 = json1.replaceAll("(?s).*\\\"id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\".*", "$1");

        Instant secondOrderTime = startTime.plus(Duration.ofMinutes(10));
        testClockHolder.setClock(Clock.fixed(secondOrderTime, ZoneId.of("UTC")));

        String json2 = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String orderId2 = json2.replaceAll("(?s).*\\\"id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\".*", "$1");

        Instant expirationCheckTime = startTime.plus(expirationConfig.getTimeout()).plusSeconds(1);
        testClockHolder.setClock(Clock.fixed(expirationCheckTime, ZoneId.of("UTC")));

        orderExpirationService.expireEligibleOrders();

        mockMvc.perform(get("/api/customers/cust-1/orders?status=EXPIRED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders", hasSize(1)))
                .andExpect(jsonPath("$.orders[0].id", is(orderId1)))
                .andExpect(jsonPath("$.orders[0].status", is("EXPIRED")));

        mockMvc.perform(get("/api/customers/cust-1/orders?status=PLACED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders", hasSize(1)))
                .andExpect(jsonPath("$.orders[0].id", is(orderId2)))
                .andExpect(jsonPath("$.orders[0].status", is("PLACED")));
    }

    @Test
    void orderBeforeTimeout_doesNotExpire() throws Exception {
        String body = """
                {
                  "customerId": "cust-1",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 10.00 }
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

        String orderId = json.replaceAll("(?s).*\\\"id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\".*", "$1");

        Order order = orderRepository.findById(orderId).orElseThrow();

        Instant futureTime = order.getCreatedAt().plus(expirationConfig.getTimeout()).minusSeconds(1);
        testClockHolder.setClock(Clock.fixed(futureTime, ZoneId.of("UTC")));

        int expiredCount = orderExpirationService.expireEligibleOrders();
        assertThat(expiredCount, is(0));

        Order stillPlaced = orderRepository.findById(orderId).orElseThrow();
        assertThat(stillPlaced.getStatus(), is(OrderStatus.PLACED));
    }

    @Test
    void multipleOrders_onlyEligibleOnesExpire() throws Exception {
        String body = """
                {
                  "customerId": "cust-1",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 10.00 }
                  ]
                }
                """;

        String json1 = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String orderId1 = json1.replaceAll("(?s).*\\\"id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\".*", "$1");

        Order order1 = orderRepository.findById(orderId1).orElseThrow();

        Instant time1Min = order1.getCreatedAt().plus(Duration.ofMinutes(1));
        testClockHolder.setClock(Clock.fixed(time1Min, ZoneId.of("UTC")));

        String json2 = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String orderId2 = json2.replaceAll("(?s).*\\\"id\\\"\\s*:\\s*\\\"([^\\\"]+)\\\".*", "$1");

        Instant timeAfterFirstExpiry = order1.getCreatedAt().plus(expirationConfig.getTimeout()).plusSeconds(1);
        testClockHolder.setClock(Clock.fixed(timeAfterFirstExpiry, ZoneId.of("UTC")));

        int expiredCount = orderExpirationService.expireEligibleOrders();
        assertThat(expiredCount, is(1));

        Order expiredOrder = orderRepository.findById(orderId1).orElseThrow();
        assertThat(expiredOrder.getStatus(), is(OrderStatus.EXPIRED));

        Order stillPlaced = orderRepository.findById(orderId2).orElseThrow();
        assertThat(stillPlaced.getStatus(), is(OrderStatus.PLACED));
    }


    @TestConfiguration
    static class TestClockConfiguration {
        @Bean
        @Primary
        public TestClockHolder testClockHolder() {
            return new TestClockHolder();
        }

        @Bean
        @Primary
        public Clock testClock(TestClockHolder holder) {
            return new Clock() {
                @Override
                public ZoneId getZone() {
                    return holder.getClock().getZone();
                }

                @Override
                public Clock withZone(ZoneId zone) {
                    return holder.getClock().withZone(zone);
                }

                @Override
                public Instant instant() {
                    return holder.getClock().instant();
                }
            };
        }
    }


    static class TestClockHolder {
        private Clock clock = Clock.systemUTC();

        public Clock getClock() {
            return clock;
        }

        public void setClock(Clock clock) {
            this.clock = clock;
        }
    }
}
