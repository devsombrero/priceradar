package com.github.devsombrero.priceradar.adapter.in.web.link;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.UUID;

/**
 * Builds the app's internal links, keeping the search query and page so
 * the user can return to the same results.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class WebLinks {

    /**
     * "/search?q=...&page=N" (page omitted when 1), or "/" without a query.
     */
    public static String search(String query, int page) {

        if (query == null || query.isBlank()) {
            return "/";
        }

        UriComponentsBuilder builder = UriComponentsBuilder.fromPath("/search")
                .queryParam("q", query.strip());

        if (page > 1) {
            builder.queryParam("page", page);
        }

        return builder.encode().toUriString();
    }

    /**
     * "/products/{id}?q=...&page=N"; query and page only when there is a query.
     */
    public static String productDetails(UUID productId, String query, int page) {

        UriComponentsBuilder builder = UriComponentsBuilder
                .fromPath("/products/{id}");

        if (query != null && !query.isBlank()) {
            builder.queryParam("q", query.strip());

            if (page > 1) {
                builder.queryParam("page", page);
            }
        }

        return builder.encode()
                .buildAndExpand(productId)
                .toUriString();
    }
}
