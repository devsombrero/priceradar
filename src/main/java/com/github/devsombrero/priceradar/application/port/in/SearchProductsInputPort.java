package com.github.devsombrero.priceradar.application.port.in;

import com.github.devsombrero.priceradar.domain.dto.ProductSearchPage;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;

import java.util.List;

public interface SearchProductsInputPort {
    List<ProductSearchResult> execute(String query);

    /**
     * Returns one page of results. The first call for a query collects the
     * results; the next pages come from the cache without a new search.
     */
    ProductSearchPage execute(String query, int page, int pageSize);
}
