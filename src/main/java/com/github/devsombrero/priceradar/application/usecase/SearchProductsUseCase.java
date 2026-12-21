package com.github.devsombrero.priceradar.application.usecase;

import com.github.devsombrero.priceradar.application.port.in.SearchProductsInputPort;
import com.github.devsombrero.priceradar.application.port.out.ProductPersistenceOutputPort;
import com.github.devsombrero.priceradar.application.port.out.SearchProviderOutputPort;
import com.github.devsombrero.priceradar.application.port.out.SearchResultCacheOutputPort;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchPage;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.exception.InvalidSearchQueryException;
import com.github.devsombrero.priceradar.domain.model.Offer;
import com.github.devsombrero.priceradar.domain.model.Product;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SearchProductsUseCase implements SearchProductsInputPort {

    private static final int DEFAULT_MAX_RESULTS = 20;

    private final SearchProviderOutputPort searchProviderOutputPort;
    private final SearchResultCacheOutputPort searchResultCacheOutputPort;
    private final ProductPersistenceOutputPort productPersistenceOutputPort;
    private final int maxResults;

    public SearchProductsUseCase(
            final SearchProviderOutputPort searchProviderOutputPort,
            final SearchResultCacheOutputPort searchResultCacheOutputPort,
            final ProductPersistenceOutputPort productPersistenceOutputPort
    ) {
        this(searchProviderOutputPort, searchResultCacheOutputPort,
                productPersistenceOutputPort, DEFAULT_MAX_RESULTS);
    }

    public SearchProductsUseCase(
            final SearchProviderOutputPort searchProviderOutputPort,
            final SearchResultCacheOutputPort searchResultCacheOutputPort,
            final ProductPersistenceOutputPort productPersistenceOutputPort,
            final int maxResults
    ) {
        this.searchProviderOutputPort = searchProviderOutputPort;
        this.searchResultCacheOutputPort = searchResultCacheOutputPort;
        this.productPersistenceOutputPort = productPersistenceOutputPort;
        this.maxResults = Math.max(1, maxResults);
    }

    @Override
    public ProductSearchPage execute(String query, int page, int pageSize) {

        String cacheKey = normalizeQuery(query).toLowerCase(Locale.ROOT);

        List<ProductSearchResult> results = cacheKey.isBlank()
                ? null
                : searchResultCacheOutputPort.findQueryResults(cacheKey).orElse(null);

        if (results == null) {
            results = execute(query);

            if (!results.isEmpty()) {
                searchResultCacheOutputPort.saveQueryResults(cacheKey, results);
            }
        }

        return ProductSearchPage.of(results, page, pageSize);
    }

    @Override
    public List<ProductSearchResult> execute(String query) {
        String normalizedQuery = normalizeQuery(query);

        if (normalizedQuery.isBlank()) {
            throw new InvalidSearchQueryException("Search query cannot be empty");
        }

        List<ProductSearchResult> searchResults =
                searchProviderOutputPort.search(normalizedQuery);

        if (searchResults == null) {
            throw new IllegalStateException(
                    "Search provider returned a null result"
            );
        }

        Map<String, ProductSearchResult> uniqueResults =
                new LinkedHashMap<>();

        for (ProductSearchResult result : searchResults) {
            if (!isValid(result)) {
                continue;
            }

            String key = buildDeduplicationKey(result);

            uniqueResults.putIfAbsent(key, result);

            if (uniqueResults.size() >= maxResults) {
                break;
            }
        }

        if (uniqueResults.isEmpty()) {
            return List.of();
        }

        // stored results carry the database ids, so the same product page
        // keeps the same id (and details link) across searches
        List<ProductSearchResult> results = List.copyOf(
                productPersistenceOutputPort.saveAll(List.copyOf(uniqueResults.values()))
        );

        searchResultCacheOutputPort.saveAll(results);

        return results;
    }

    private String normalizeQuery(String query) {

        if (query == null) {
            return "";
        }

        return query.strip().replaceAll("\\s+", " ");
    }

    private boolean isValid(ProductSearchResult result) {

        if (result == null) {
            return false;
        }

        Product product = result.product();
        Offer offer = result.offer();

        if (product.getId() == null || offer.getId() == null) {
            return false;
        }

        if (!product.getId().equals(offer.getProductId())) {
            return false;
        }

        if (product.getName() == null || product.getName().isBlank()) {
            return false;
        }

        if (offer.getStoreName() == null || offer.getStoreName().isBlank()) {
            return false;
        }

        if (offer.getProductUrl() == null || offer.getProductUrl().isBlank()) {
            return false;
        }

        if (offer.getCurrentPrice() == null
                || offer.getCurrentPrice().signum() <= 0) {
            return false;
        }

        return offer.getCurrency() != null
                && !offer.getCurrency().isBlank();
    }

    private String buildDeduplicationKey(ProductSearchResult result) {

        Offer offer = result.offer();

        return offer.getStoreName().strip().toLowerCase(Locale.ROOT)
                + "::"
                + offer.getProductUrl().strip();
    }
}
