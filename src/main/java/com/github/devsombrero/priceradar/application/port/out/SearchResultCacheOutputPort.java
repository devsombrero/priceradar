package com.github.devsombrero.priceradar.application.port.out;

import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Keeps recent search results so a product can be opened after the search.
 */
public interface SearchResultCacheOutputPort {

    void saveAll(List<ProductSearchResult> results);

    Optional<ProductSearchResult> findByProductId(UUID productId);

    void saveQueryResults(String query, List<ProductSearchResult> results);

    Optional<List<ProductSearchResult>> findQueryResults(String query);
}
