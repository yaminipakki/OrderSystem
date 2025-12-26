package com.example.ecommerce.promo.config;

import com.example.ecommerce.promo.model.Promotion;
import com.example.ecommerce.promo.model.PromotionType;
import com.example.ecommerce.promo.repo.PromotionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Configuration
public class PromotionBootstrap {

    @Bean
    CommandLineRunner seedDefaultPromotions(PromotionRepository repository) {
        return args -> {
            Promotion flat5 = new Promotion(
                    "FLAT5",
                    PromotionType.FLAT_AMOUNT,
                    null,
                    null,
                    new BigDecimal("5.00").setScale(2, RoundingMode.HALF_UP),
                    null
            );
            repository.save(flat5);
        };
    }
}
