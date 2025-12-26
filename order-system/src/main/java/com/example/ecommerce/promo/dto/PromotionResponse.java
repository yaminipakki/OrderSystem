package com.example.ecommerce.promo.dto;

import com.example.ecommerce.promo.model.Promotion;
import com.example.ecommerce.promo.model.PromotionType;

import java.math.BigDecimal;
import java.time.Instant;

public class PromotionResponse {

    private final String code;
    private final PromotionType type;
    private final String itemId;
    private final BigDecimal percentOff;
    private final BigDecimal flatAmount;
    private final Instant expiresAt;

    public PromotionResponse(String code,
                             PromotionType type,
                             String itemId,
                             BigDecimal percentOff,
                             BigDecimal flatAmount,
                             Instant expiresAt) {
        this.code = code;
        this.type = type;
        this.itemId = itemId;
        this.percentOff = percentOff;
        this.flatAmount = flatAmount;
        this.expiresAt = expiresAt;
    }

    public static PromotionResponse from(Promotion p) {
        return new PromotionResponse(
                p.getCode(),
                p.getType(),
                p.getItemId(),
                p.getPercentOff(),
                p.getFlatAmount(),
                p.getExpiresAt()
        );
    }

    public String getCode() { return code; }
    public PromotionType getType() { return type; }
    public String getItemId() { return itemId; }
    public BigDecimal getPercentOff() { return percentOff; }
    public BigDecimal getFlatAmount() { return flatAmount; }
    public Instant getExpiresAt() { return expiresAt; }
}
