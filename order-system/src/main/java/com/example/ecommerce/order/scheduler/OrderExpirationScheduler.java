package com.example.ecommerce.order.scheduler;

import com.example.ecommerce.order.config.ExpirationConfig;
import com.example.ecommerce.order.service.OrderExpirationService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(OrderExpirationScheduler.class);

    private final OrderExpirationService orderExpirationService;
    private final ExpirationConfig expirationConfig;

    public OrderExpirationScheduler(OrderExpirationService orderExpirationService,
                                    ExpirationConfig expirationConfig) {
        this.orderExpirationService = orderExpirationService;
        this.expirationConfig = expirationConfig;
    }

    @PostConstruct
    public void init() {
        log.info("Order expiration scheduler initialized with timeout={}, check-interval={}",
            expirationConfig.getTimeout(), expirationConfig.getCheckInterval());
    }

    @Scheduled(fixedDelayString = "#{@expirationConfig.getCheckInterval().toMillis()}")
    public void checkExpiredOrders() {
        try {
            orderExpirationService.expireEligibleOrders();
        } catch (Exception e) {
            log.error("Error during order expiration check: {}", e.getMessage(), e);
        }
    }
}
