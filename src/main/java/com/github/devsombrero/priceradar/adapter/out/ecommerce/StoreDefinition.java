package com.github.devsombrero.priceradar.adapter.out.ecommerce;

import java.util.List;

/**
 * Static data that describes a supported e-commerce store.
 *
 * @param id                  stable identifier used in configuration
 * @param displayName         name shown to the user
 * @param domains             registrable domains; subdomains also match
 * @param productPathRegexes  regexes matched against the URL path of product pages
 * @param titleNoiseRegexes   regexes removed from search titles (store suffixes, promos)
 * @param pageScrapingAllowed false when the store blocks automated access to product pages
 * @param selectors           CSS selectors for the product page
 */
public record StoreDefinition(
        String id,
        String displayName,
        List<String> domains,
        List<String> productPathRegexes,
        List<String> titleNoiseRegexes,
        boolean pageScrapingAllowed,
        StoreSelectors selectors
) {

    public StoreDefinition {
        domains = List.copyOf(domains);
        productPathRegexes = List.copyOf(productPathRegexes);
        titleNoiseRegexes = List.copyOf(titleNoiseRegexes);
        selectors = selectors == null ? StoreSelectors.NONE : selectors;
    }
}
