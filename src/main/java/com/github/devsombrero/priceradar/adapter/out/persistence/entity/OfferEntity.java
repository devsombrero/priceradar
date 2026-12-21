package com.github.devsombrero.priceradar.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "offers")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OfferEntity extends UuidBaseEntity {

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "store_name", length = 100)
    private String storeName;

    @Column(name = "product_url")
    private String productUrl;

    @Column(name = "canonical_url", unique = true)
    private String canonicalUrl;

    @Column(name = "current_price", precision = 12, scale = 2)
    private BigDecimal currentPrice;

    @Column(name = "currency")
    private String currency;

    @Column(name = "last_checked_at", nullable = false)
    private OffsetDateTime lastCheckedAt;

    public OfferEntity(UUID id) {
        super(id);
    }
}
