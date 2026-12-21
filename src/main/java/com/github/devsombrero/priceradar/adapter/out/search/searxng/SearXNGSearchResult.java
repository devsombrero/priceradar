package com.github.devsombrero.priceradar.adapter.out.search.searxng;

import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;

import java.util.List;

/**
 * What a SearXNG search produced: offers from product pages and the listing
 * (category / search) pages of supported stores, to be read separately.
 */
public record SearXNGSearchResult(
        List<ProductSearchResult> offers,
        List<String> listingUrls,
        int rawResults
) {

    public SearXNGSearchResult {
        offers = List.copyOf(offers);
        listingUrls = List.copyOf(listingUrls);
    }
}
