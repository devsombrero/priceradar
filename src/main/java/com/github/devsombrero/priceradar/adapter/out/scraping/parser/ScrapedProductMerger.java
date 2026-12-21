package com.github.devsombrero.priceradar.adapter.out.scraping.parser;

import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Combines partial data from several sources, given in priority order.
 * Each field takes the first non-null value; price and currency come
 * together from the first source with a valid price, and the currency
 * falls back to the first source that has one.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class ScrapedProductMerger {

    static ScrapedProduct merge(List<ScrapedProduct> sources) {

        String name = null;
        String description = null;
        String imageUrl = null;
        BigDecimal price = null;
        String currency = null;

        for (ScrapedProduct source : sources) {
            name = name != null ? name : source.name();
            description = description != null ? description : source.description();
            imageUrl = imageUrl != null ? imageUrl : source.imageUrl();

            if (price == null && source.hasValidPrice()) {
                price = source.price();
                currency = source.currency();
            }
        }

        if (currency == null) {
            currency = sources.stream()
                    .map(ScrapedProduct::currency)
                    .filter(value -> value != null)
                    .findFirst()
                    .orElse(null);
        }

        return new ScrapedProduct(name, description, imageUrl, price, currency);
    }
}
