package com.example.ecommerce.order.config;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConfigurationProperties(prefix = "order.expiration")
public class ExpirationConfig {

    private Duration timeout;
    private Duration checkInterval;

    public Duration getTimeout() {
        return timeout;
    }

    public void setTimeout(Duration timeout) {
        this.timeout = timeout;
    }

    public Duration getCheckInterval() {
        return checkInterval;
    }

    public void setCheckInterval(Duration checkInterval) {
        this.checkInterval = checkInterval;
    }

    @PostConstruct
    public void validate() {
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException(
                "order.expiration.timeout must be a positive duration (e.g., '30m', '1h', '2h')"
            );
        }
        if (checkInterval == null || checkInterval.isNegative() || checkInterval.isZero()) {
            throw new IllegalArgumentException(
                "order.expiration.check-interval must be a positive duration (e.g., '1m', '5m', '10m')"
            );
        }
    }
}
