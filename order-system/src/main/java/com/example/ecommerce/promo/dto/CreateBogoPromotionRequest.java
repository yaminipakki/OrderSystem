package com.example.ecommerce.promo.dto;

import jakarta.validation.constraints.NotBlank;

public class CreateBogoPromotionRequest {

    @NotBlank(message = "code is required")
    private String code;

    @NotBlank(message = "itemId is required")
    private String itemId;

    private String expiresAt;

    public String getCode() { return code; }
    public String getItemId() { return itemId; }
    public String getExpiresAt() { return expiresAt; }

    public void setCode(String code) { this.code = code; }
    public void setItemId(String itemId) { this.itemId = itemId; }
    public void setExpiresAt(String expiresAt) { this.expiresAt = expiresAt; }
}
