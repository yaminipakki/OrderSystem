package com.example.ecommerce.promo.service;

import com.example.ecommerce.exception.BadRequestException;
import com.example.ecommerce.order.model.OrderItem;
import com.example.ecommerce.promo.model.Promotion;
import com.example.ecommerce.promo.model.PromotionType;
import com.example.ecommerce.promo.repo.PromotionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

@Service
public class PromotionService {

    private final PromotionRepository repository;

    public PromotionService(PromotionRepository repository) {
        this.repository = repository;
    }

    public BigDecimal discountFor(String promoCode, List<OrderItem> items, BigDecimal subtotal) {
        if (promoCode == null || promoCode.isBlank()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (subtotal == null) {
            throw new BadRequestException("subtotal is required for promotion calculation");
        }

        Promotion promotion = repository.findByCode(promoCode)
                .orElseThrow(() -> new BadRequestException("Invalid promotion code"));

        if (promotion.getExpiresAt() != null && Instant.now().isAfter(promotion.getExpiresAt())) {
            throw new BadRequestException("Promotion code expired");
        }

        BigDecimal discount = switch (promotion.getType()) {
            case FLAT_AMOUNT -> flatAmountDiscount(promotion, subtotal);
            case PERCENT_OFF -> percentOffDiscount(promotion, items, subtotal);
            case BUY_ONE_GET_ONE -> bogoDiscount(promotion, items);
        };

        if (discount.compareTo(subtotal) > 0) {
            discount = subtotal;
        }

        return discount.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal flatAmountDiscount(Promotion promotion, BigDecimal subtotal) {
        BigDecimal amt = promotion.getFlatAmount();
        if (amt == null) {
            throw new BadRequestException("Promotion is misconfigured");
        }
        return amt.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal percentOffDiscount(Promotion promotion, List<OrderItem> items, BigDecimal subtotal) {
        BigDecimal percent = promotion.getPercentOff();
        if (percent == null) {
            throw new BadRequestException("Promotion is misconfigured");
        }

        BigDecimal base;
        if (promotion.getItemId() != null && !promotion.getItemId().isBlank()) {
            String targetItem = promotion.getItemId();
            base = items.stream()
                    .filter(i -> i.getItemId().equals(targetItem))
                    .map(i -> i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        } else {
            base = subtotal;
        }

        BigDecimal fraction = percent.divide(new BigDecimal("100.00"), 6, RoundingMode.HALF_UP);
        return base.multiply(fraction);
    }

    private BigDecimal bogoDiscount(Promotion promotion, List<OrderItem> items) {
        String targetItem = promotion.getItemId();
        if (targetItem == null || targetItem.isBlank()) {
            throw new BadRequestException("Promotion is misconfigured");
        }

        return items.stream()
                .filter(i -> i.getItemId().equals(targetItem))
                .map(i -> {
                    int freeQty = i.getQuantity() / 2;
                    return i.getUnitPrice().multiply(BigDecimal.valueOf(freeQty));
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
