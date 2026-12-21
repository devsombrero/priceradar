package com.github.devsombrero.priceradar.adapter.out.scraping.model;

import java.math.BigDecimal;

/**
 * A price and its ISO 4217 currency; either may be absent.
 */
public record PriceQuote(BigDecimal amount, String currency) {

    public static final PriceQuote EMPTY = new PriceQuote(null, null);

    public boolean hasAmount() {
        return amount != null;
    }
}
