package com.github.devsombrero.priceradar.adapter.out.persistence.mapper;

import com.github.devsombrero.priceradar.adapter.out.persistence.entity.OfferEntity;
import com.github.devsombrero.priceradar.adapter.out.persistence.entity.ProductEntity;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.model.Offer;
import com.github.devsombrero.priceradar.domain.model.Product;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * Converts between the domain model and the JPA entities. The domain uses
 * local date-times in the application time zone; the database stores
 * timestamps with time zone.
 */
@Component
public class ProductPersistenceMapper {

    private final Clock clock;

    public ProductPersistenceMapper() {
        this(Clock.systemDefaultZone());
    }

    public ProductPersistenceMapper(Clock clock) {
        this.clock = clock;
    }

    public ProductEntity toNewEntity(Product product) {

        ProductEntity entity = new ProductEntity(product.getId());
        entity.setCreatedAt(toOffset(product.getCreatedAt()));
        updateEntity(entity, product);

        return entity;
    }

    /**
     * Refreshes the stored data; values the new data lacks are kept.
     */
    public void updateEntity(ProductEntity entity, Product product) {

        if (product.getName() != null) {
            entity.setName(product.getName());
        }
        if (product.getDescription() != null) {
            entity.setDescription(product.getDescription());
        }
        if (product.getImageUrl() != null) {
            entity.setImageUrl(product.getImageUrl());
        }
    }

    public OfferEntity toNewEntity(Offer offer, String canonicalUrl) {

        OfferEntity entity = new OfferEntity(offer.getId());
        entity.setProductId(offer.getProductId());
        entity.setCanonicalUrl(canonicalUrl);
        entity.setCurrentPrice(offer.getCurrentPrice());
        updateEntity(entity, offer);

        return entity;
    }

    /**
     * Refreshes store, URL, currency and check time. The price is changed by
     * the caller, which also records the price history.
     */
    public void updateEntity(OfferEntity entity, Offer offer) {

        entity.setStoreName(offer.getStoreName());
        entity.setProductUrl(offer.getProductUrl());
        entity.setCurrency(offer.getCurrency());
        entity.setLastCheckedAt(toOffset(offer.getLastCheckedAt()));
    }

    public ProductSearchResult toDomain(ProductEntity productEntity, OfferEntity offerEntity) {

        Product product = new Product(
                productEntity.getId(),
                productEntity.getName(),
                productEntity.getDescription(),
                productEntity.getImageUrl()
        );
        product.setCreatedAt(toLocal(productEntity.getCreatedAt()));

        Offer offer = new Offer(
                offerEntity.getId(),
                offerEntity.getProductId(),
                offerEntity.getStoreName(),
                offerEntity.getProductUrl(),
                offerEntity.getCurrentPrice(),
                offerEntity.getCurrency()
        );
        offer.setLastCheckedAt(toLocal(offerEntity.getLastCheckedAt()));

        return new ProductSearchResult(product, offer);
    }

    public OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }

    private OffsetDateTime toOffset(LocalDateTime dateTime) {
        return dateTime == null
                ? now()
                : dateTime.atZone(zone()).toOffsetDateTime();
    }

    private LocalDateTime toLocal(OffsetDateTime dateTime) {
        return dateTime == null
                ? null
                : dateTime.atZoneSameInstant(zone()).toLocalDateTime();
    }

    private ZoneId zone() {
        return clock.getZone();
    }
}
