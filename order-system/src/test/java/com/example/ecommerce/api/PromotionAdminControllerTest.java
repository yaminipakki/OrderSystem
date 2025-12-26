package com.example.ecommerce.api;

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

import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PromotionAdminControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    PromotionRepository promotionRepository;

    @BeforeEach
    void reset() {
        promotionRepository.deleteAll();
        promotionRepository.save(new Promotion("FLAT5", PromotionType.FLAT_AMOUNT, null, null, new java.math.BigDecimal("5.00"), null));
    }

    @Test
    void createPercentPromotion_returns201() throws Exception {
        String body = "{\"code\":\"SAVE5\",\"percentOff\":5.0,\"expiresAt\":\"%s\"}"
                .formatted(Instant.now().plusSeconds(3600).toString());

        mockMvc.perform(post("/api/admin/promotions/percent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("SAVE5"))
                .andExpect(jsonPath("$.type").value("PERCENT_OFF"))
                .andExpect(jsonPath("$.percentOff").value(5.00));
    }

    @Test
    void createBogoPromotion_returns201() throws Exception {
        String body = "{\"code\":\"B1G1-SKU1\",\"itemId\":\"sku-1\",\"expiresAt\":\"%s\"}"
                .formatted(Instant.now().plusSeconds(3600).toString());

        mockMvc.perform(post("/api/admin/promotions/bogo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("B1G1-SKU1"))
                .andExpect(jsonPath("$.type").value("BUY_ONE_GET_ONE"))
                .andExpect(jsonPath("$.itemId").value("sku-1"));
    }

    @Test
    void createPromotion_invalidExpiry_returns400() throws Exception {
        String body = "{\"code\":\"SAVE5\",\"percentOff\":5.0,\"expiresAt\":\"not-a-date\"}";

        mockMvc.perform(post("/api/admin/promotions/percent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createPromotion_pastExpiry_returns400() throws Exception {
        String body = "{\"code\":\"SAVE5\",\"percentOff\":5.0,\"expiresAt\":\"%s\"}"
                .formatted(Instant.now().minusSeconds(60).toString());

        mockMvc.perform(post("/api/admin/promotions/percent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }
}
