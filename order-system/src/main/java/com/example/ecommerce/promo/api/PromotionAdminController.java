package com.example.ecommerce.promo.api;

import com.example.ecommerce.exception.BadRequestException;
import com.example.ecommerce.promo.dto.CreateBogoPromotionRequest;
import com.example.ecommerce.promo.dto.CreatePercentPromotionRequest;
import com.example.ecommerce.promo.dto.PromotionResponse;
import com.example.ecommerce.promo.model.Promotion;
import com.example.ecommerce.promo.model.PromotionType;
import com.example.ecommerce.promo.repo.PromotionRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;

@RestController
@RequestMapping("/api/admin/promotions")
public class PromotionAdminController {

    private final PromotionRepository repository;

    public PromotionAdminController(PromotionRepository repository) {
        this.repository = repository;
    }

    @PostMapping("/percent")
    @ResponseStatus(HttpStatus.CREATED)
    public PromotionResponse createPercent(@Valid @RequestBody CreatePercentPromotionRequest request) {
        Instant expiresAt = parseOptionalInstant(request.getExpiresAt());
        if (expiresAt != null && Instant.now().isAfter(expiresAt)) {
            throw new BadRequestException("expiresAt must be in the future");
        }

        BigDecimal percent = request.getPercentOff().setScale(2, RoundingMode.HALF_UP);

        Promotion p = new Promotion(
                request.getCode().trim(),
                PromotionType.PERCENT_OFF,
                (request.getItemId() == null || request.getItemId().isBlank()) ? null : request.getItemId().trim(),
                percent,
                null,
                expiresAt
        );

        return PromotionResponse.from(repository.save(p));
    }

    @PostMapping("/bogo")
    @ResponseStatus(HttpStatus.CREATED)
    public PromotionResponse createBogo(@Valid @RequestBody CreateBogoPromotionRequest request) {
        Instant expiresAt = parseOptionalInstant(request.getExpiresAt());
        if (expiresAt != null && Instant.now().isAfter(expiresAt)) {
            throw new BadRequestException("expiresAt must be in the future");
        }

        Promotion p = new Promotion(
                request.getCode().trim(),
                PromotionType.BUY_ONE_GET_ONE,
                request.getItemId().trim(),
                null,
                null,
                expiresAt
        );

        return PromotionResponse.from(repository.save(p));
    }

    @GetMapping
    public List<PromotionResponse> list() {
        return repository.findAll().stream().map(PromotionResponse::from).toList();
    }

    private Instant parseOptionalInstant(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Instant.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw new BadRequestException("Invalid expiresAt format. Use ISO-8601 like 2026-01-01T00:00:00Z");
        }
    }
}
