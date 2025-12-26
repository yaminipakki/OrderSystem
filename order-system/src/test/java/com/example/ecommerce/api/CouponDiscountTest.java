package com.example.ecommerce.api;

import com.example.ecommerce.order.repo.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CouponDiscountTest {

    @Autowired MockMvc mockMvc;
    @Autowired OrderRepository orderRepository;

    @BeforeEach
    void setup() {
        orderRepository.deleteAll();
    }

    @Test
    void submitOrder_withFlat5Coupon_appliesDiscount_andRecomputesTotals() throws Exception {
        String body = """
                {
                  "customerId": "cust-1",
                  "couponCode": "FLAT5",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 10.00 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal", is(10.00)))
                .andExpect(jsonPath("$.discount", is(5.00)))
                .andExpect(jsonPath("$.taxableSubtotal", is(5.00)))
                .andExpect(jsonPath("$.tax", is(0.41)))
                .andExpect(jsonPath("$.total", is(5.41)));
    }

    @Test
    void submitOrder_invalidCoupon_returns400() throws Exception {
        String body = """
                {
                  "customerId": "cust-1",
                  "couponCode": "NOPE",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 10.00 }
                  ]
                }
                """;
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is("BAD_REQUEST")));
    }

    @Test
    void submitOrder_discountNeverExceedsSubtotal() throws Exception {
        String body = """
                {
                  "customerId": "cust-1",
                  "couponCode": "FLAT5",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 3.00 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal", is(3.00)))
                .andExpect(jsonPath("$.discount", is(3.00)))
                .andExpect(jsonPath("$.taxableSubtotal", is(0.00)))
                .andExpect(jsonPath("$.tax", is(0.00)))
                .andExpect(jsonPath("$.total", is(0.00)));
    }

    @Test
    void submitOrder_noCoupon_appliesZeroDiscount() throws Exception {
        String body = """
                {
                  "customerId": "cust-1",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 10.00 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal", is(10.00)))
                .andExpect(jsonPath("$.discount", is(0.00)))
                .andExpect(jsonPath("$.taxableSubtotal", is(10.00)))
                .andExpect(jsonPath("$.tax", is(0.83)))
                .andExpect(jsonPath("$.total", is(10.83)));
    }

    @Test
    void submitOrder_couponWithWhitespace_trimmedAndAccepted() throws Exception {
        String body = """
                {
                  "customerId": "cust-1",
                  "couponCode": "  FLAT5  ",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 10.00 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal", is(10.00)))
                .andExpect(jsonPath("$.discount", is(5.00)))
                .andExpect(jsonPath("$.taxableSubtotal", is(5.00)))
                .andExpect(jsonPath("$.tax", is(0.41)))
                .andExpect(jsonPath("$.total", is(5.41)));
    }

    @Test
    void submitOrder_caseInsensitiveCoupon_accepted() throws Exception {
        String bodyLowerCase = """
                {
                  "customerId": "cust-1",
                  "couponCode": "flat5",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 10.00 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyLowerCase))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discount", is(5.00)));

        String bodyMixedCase = """
                {
                  "customerId": "cust-1",
                  "couponCode": "Flat5",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 10.00 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyMixedCase))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.discount", is(5.00)));
    }

    @Test
    void submitOrder_subtotalEqualsDiscount_zeroTotal() throws Exception {
        String body = """
                {
                  "customerId": "cust-1",
                  "couponCode": "FLAT5",
                  "items": [
                    { "itemId": "ITEM-1", "quantity": 1, "unitPrice": 5.00 }
                  ]
                }
                """;

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal", is(5.00)))
                .andExpect(jsonPath("$.discount", is(5.00)))
                .andExpect(jsonPath("$.taxableSubtotal", is(0.00)))
                .andExpect(jsonPath("$.tax", is(0.00)))
                .andExpect(jsonPath("$.total", is(0.00)));
    }

    @Test
    void cartCheckout_withValidCoupon_appliesDiscount() throws Exception {
        String addItemBody = """
                {
                  "itemId": "ITEM-1",
                  "quantity": 2,
                  "unitPrice": 10.00
                }
                """;

        mockMvc.perform(post("/api/carts/cust-test-coupon/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemBody))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/carts/cust-test-coupon/checkout")
                        .param("couponCode", "FLAT5"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal", is(20.00)))
                .andExpect(jsonPath("$.discount", is(5.00)))
                .andExpect(jsonPath("$.taxableSubtotal", is(15.00)))
                .andExpect(jsonPath("$.tax", is(1.24)))
                .andExpect(jsonPath("$.total", is(16.24)));
    }
}
