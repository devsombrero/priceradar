package com.github.devsombrero.priceradar.domain.dto;

import com.github.devsombrero.priceradar.domain.model.Offer;
import com.github.devsombrero.priceradar.domain.model.Product;

import java.util.Objects;

public record ProductSearchResult(
        Product product,
        Offer offer
) {

    public ProductSearchResult {
        Objects.requireNonNull(product, "Product cannot be null");
        Objects.requireNonNull(offer, "Offer cannot be null");

        if (!Objects.equals(product.getId(), offer.getProductId())) {
            throw new IllegalArgumentException(
                    "Offer must belong to the provided product"
            );
        }
    }
}