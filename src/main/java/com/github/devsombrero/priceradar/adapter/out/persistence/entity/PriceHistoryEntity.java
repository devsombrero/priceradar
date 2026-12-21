package com.github.devsombrero.priceradar.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "price_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PriceHistoryEntity extends UuidBaseEntity {

    @Column(name = "offer_id", nullable = false, updatable = false)
    private UUID offerId;

    @Column(name = "price", precision = 12, scale = 2, updatable = false)
    private BigDecimal price;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private OffsetDateTime recordedAt;

    public PriceHistoryEntity(UUID offerId, BigDecimal price, OffsetDateTime recordedAt) {
        super(UUID.randomUUID());
        this.offerId = offerId;
        this.price = price;
        this.recordedAt = recordedAt;
    }
}
