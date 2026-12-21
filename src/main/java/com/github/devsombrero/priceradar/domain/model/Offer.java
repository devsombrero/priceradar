package com.github.devsombrero.priceradar.domain.model;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public class Offer implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private UUID id;

    private UUID productId;

    private String storeName;

    private String productUrl;

    private BigDecimal currentPrice;

    private String currency;

    private LocalDateTime lastCheckedAt;

    public Offer() {}


    public Offer(
            final UUID id,
            final UUID productId,
            final String storeName,
            final String productUrl,
            final BigDecimal currentPrice,
            final String currency
    ) {
        this.id = id;
        this.productId = productId;
        this.storeName = storeName;
        this.productUrl = productUrl;
        this.currentPrice = currentPrice;
        this.currency = currency;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public BigDecimal getCurrentPrice() {
        return currentPrice;
    }

    public void setCurrentPrice(BigDecimal currentPrice) {
        this.currentPrice = currentPrice;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public LocalDateTime getLastCheckedAt() {
        return lastCheckedAt;
    }

    public void setLastCheckedAt(LocalDateTime lastCheckedAt) {
        this.lastCheckedAt = lastCheckedAt;
    }

    public UUID getProductId() {
        return productId;
    }

    public void setProductId(UUID productId) {
        this.productId = productId;
    }

    public String getProductUrl() {
        return productUrl;
    }

    public void setProductUrl(String productUrl) {
        this.productUrl = productUrl;
    }

    public String getStoreName() {
        return storeName;
    }

    public void setStoreName(String storeName) {
        this.storeName = storeName;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Offer offer = (Offer) o;
        return Objects.equals(getId(), offer.getId()) && Objects.equals(getProductId(), offer.getProductId()) && Objects.equals(getStoreName(), offer.getStoreName()) && Objects.equals(getProductUrl(), offer.getProductUrl()) && Objects.equals(getCurrentPrice(), offer.getCurrentPrice()) && Objects.equals(getCurrency(), offer.getCurrency()) && Objects.equals(getLastCheckedAt(), offer.getLastCheckedAt());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), getProductId(), getStoreName(), getProductUrl(), getCurrentPrice(), getCurrency(), getLastCheckedAt());
    }
}
