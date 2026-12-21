package com.github.devsombrero.priceradar.application.port.out;

import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductPersistenceOutputPort {

    /**
     * Stores products and their offers. An offer for a product page that is
     * already stored is updated instead of duplicated, and keeps its ids.
     *
     * @return the results as stored, in the same order, with the stored ids
     */
    List<ProductSearchResult> saveAll(List<ProductSearchResult> results);

    /**
     * The stored product with its most recently checked offer.
     */
    Optional<ProductSearchResult> findByProductId(UUID productId);
}
