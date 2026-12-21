package com.github.devsombrero.priceradar.adapter.out.scraping.model;

import java.math.BigDecimal;

/**
 * Product data read from an e-commerce product page.
 * Every field is optional: a page may expose only part of the data.
 */
public record ScrapedProduct(
        String name,
        String description,
        String imageUrl,
        BigDecimal price,
        String currency
) {

    /** No data found. */
    public static final ScrapedProduct EMPTY = new ScrapedProduct(null, null, null, null, null);

    public boolean hasValidPrice() {
        return price != null && price.signum() > 0;
    }

    public boolean isEmpty() {
        return name == null
                && description == null
                && imageUrl == null
                && price == null
                && currency == null;
    }
}
