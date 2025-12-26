package com.example.ecommerce.api;

import com.example.ecommerce.order.repo.OrderRepository;
import com.example.ecommerce.promo.model.Promotion;
import com.example.ecommerce.promo.model.PromotionType;
import com.example.ecommerce.promo.repo.PromotionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PromotionApplicationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    PromotionRepository promotionRepository;

    @Autowired
    OrderRepository orderRepository;

    @BeforeEach
    void reset() {
        orderRepository.deleteAll();
        promotionRepository.deleteAll();
        promotionRepository.save(new Promotion("FLAT5", PromotionType.FLAT_AMOUNT, null, null, new java.math.BigDecimal("5.00"), null));
    }

    @Test
    void percentPromotion_appliesDiscountOnOrderCreation() throws Exception {
        String promoBody = "{\"code\":\"SAVE5\",\"percentOff\":5.0,\"expiresAt\":\"%s\"}"
                .formatted(Instant.now().plusSeconds(3600).toString());

        mockMvc.perform(post("/api/admin/promotions/percent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(promoBody))
                .andExpect(status().isCreated());

        String orderBody = "{\"customerId\":\"cust-promo\",\"couponCode\":\"SAVE5\",\"items\":[{\"itemId\":\"ITEM-1\",\"quantity\":2,\"unitPrice\":10.00}]}";

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal", is(20.00)))
                .andExpect(jsonPath("$.discount", is(1.00)))
                .andExpect(jsonPath("$.taxableSubtotal", is(19.00)))
                .andExpect(jsonPath("$.tax", is(1.57)))
                .andExpect(jsonPath("$.total", is(20.57)));
    }

    @Test
    void bogoPromotion_appliesItemLevelDiscount() throws Exception {
        String promoBody = "{\"code\":\"B1G1-ITEM1\",\"itemId\":\"ITEM-1\",\"expiresAt\":\"%s\"}"
                .formatted(Instant.now().plusSeconds(3600).toString());

        mockMvc.perform(post("/api/admin/promotions/bogo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(promoBody))
                .andExpect(status().isCreated());

        String orderBody = "{\"customerId\":\"cust-bogo\",\"couponCode\":\"B1G1-ITEM1\",\"items\":[{\"itemId\":\"ITEM-1\",\"quantity\":3,\"unitPrice\":10.00}]}";

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subtotal", is(30.00)))
                .andExpect(jsonPath("$.discount", is(10.00)))
                .andExpect(jsonPath("$.taxableSubtotal", is(20.00)))
                .andExpect(jsonPath("$.tax", is(1.65)))
                .andExpect(jsonPath("$.total", is(21.65)));
    }

    @Test
    void expiredPromotion_returns400() throws Exception {
        Promotion expired = new Promotion(
                "EXPIRED5",
                PromotionType.PERCENT_OFF,
                null,
                new BigDecimal("5.00"),
                null,
                Instant.now().minusSeconds(10)
        );
        promotionRepository.save(expired);

        String orderBody = "{\"customerId\":\"cust-exp\",\"couponCode\":\"EXPIRED5\",\"items\":[{\"itemId\":\"ITEM-1\",\"quantity\":2,\"unitPrice\":10.00}]}";

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody))
                .andExpect(status().isBadRequest());
    }
}
