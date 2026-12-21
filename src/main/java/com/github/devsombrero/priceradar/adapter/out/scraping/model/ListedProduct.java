package com.github.devsombrero.priceradar.adapter.out.scraping.model;

import java.math.BigDecimal;

/**
 * A product read from a store listing (category or search) page.
 */
public record ListedProduct(
        String url,
        String name,
        String description,
        String imageUrl,
        BigDecimal price,
        String currency
) {

    public boolean isValid() {
        return url != null
                && name != null && !name.isBlank()
                && price != null && price.signum() > 0;
    }
}
