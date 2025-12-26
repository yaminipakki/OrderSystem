package com.example.ecommerce.promo.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public class CreatePercentPromotionRequest {

    @NotBlank(message = "code is required")
    private String code;

    private String itemId;

    @DecimalMin(value = "0.01", message = "percentOff must be > 0")
    @DecimalMax(value = "100.00", message = "percentOff must be <= 100")
    private BigDecimal percentOff;

    private String expiresAt;

    public String getCode() { return code; }
    public String getItemId() { return itemId; }
    public BigDecimal getPercentOff() { return percentOff; }
    public String getExpiresAt() { return expiresAt; }

    public void setCode(String code) { this.code = code; }
    public void setItemId(String itemId) { this.itemId = itemId; }
    public void setPercentOff(BigDecimal percentOff) { this.percentOff = percentOff; }
    public void setExpiresAt(String expiresAt) { this.expiresAt = expiresAt; }
}
