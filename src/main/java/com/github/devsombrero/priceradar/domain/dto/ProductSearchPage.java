package com.github.devsombrero.priceradar.domain.dto;

import java.util.List;

/**
 * One page of search results.
 *
 * @param items      results on this page
 * @param page       1-based page number
 * @param pageSize   maximum results per page
 * @param totalItems results across all pages
 */
public record ProductSearchPage(
        List<ProductSearchResult> items,
        int page,
        int pageSize,
        int totalItems
) {

    public ProductSearchPage {
        items = items == null ? List.of() : List.copyOf(items);
    }

    public int totalPages() {
        return totalItems == 0 ? 0 : (totalItems + pageSize - 1) / pageSize;
    }

    public boolean hasPrevious() {
        return page > 1;
    }

    public boolean hasNext() {
        return page < totalPages();
    }

    public static ProductSearchPage of(List<ProductSearchResult> all, int requestedPage, int pageSize) {

        int size = Math.max(1, pageSize);
        int total = all.size();
        int lastPage = Math.max(1, (total + size - 1) / size);
        int page = Math.min(Math.max(1, requestedPage), lastPage);
        int from = Math.min((page - 1) * size, total);
        int to = Math.min(from + size, total);

        return new ProductSearchPage(all.subList(from, to), page, size, total);
    }
}
