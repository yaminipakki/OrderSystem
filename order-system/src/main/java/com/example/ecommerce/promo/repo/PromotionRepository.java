package com.example.ecommerce.promo.repo;

import com.example.ecommerce.promo.model.Promotion;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class PromotionRepository {

    private final ConcurrentHashMap<String, Promotion> byCode = new ConcurrentHashMap<>();

    public Promotion save(Promotion promotion) {
        byCode.put(normalize(promotion.getCode()), promotion);
        return promotion;
    }

    public Optional<Promotion> findByCode(String code) {
        if (code == null) return Optional.empty();
        return Optional.ofNullable(byCode.get(normalize(code)));
    }

    public List<Promotion> findAll() {
        return new ArrayList<>(byCode.values());
    }

    public void deleteAll() {
        byCode.clear();
    }

    private String normalize(String code) {
        return code.trim().toUpperCase();
    }
}
