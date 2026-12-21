package com.github.devsombrero.priceradar.adapter.out.search.factory;

import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.model.Offer;
import com.github.devsombrero.priceradar.domain.model.Product;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Builds a product and its offer, linked by a new product id and marked as
 * checked now. Shared by every source that turns store data into results.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ProductSearchResultFactory {

    public static ProductSearchResult create(
            String name,
            String description,
            String imageUrl,
            String storeName,
            String productUrl,
            BigDecimal price,
            String currency
    ) {

        UUID productId = UUID.randomUUID();

        Product product = new Product(productId, name, description, imageUrl);

        Offer offer = new Offer(
                UUID.randomUUID(),
                productId,
                storeName,
                productUrl,
                price,
                currency
        );

        offer.setLastCheckedAt(LocalDateTime.now());

        return new ProductSearchResult(product, offer);
    }
}
