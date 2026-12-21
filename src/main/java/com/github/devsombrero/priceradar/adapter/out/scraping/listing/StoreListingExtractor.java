package com.github.devsombrero.priceradar.adapter.out.scraping.listing;

/**
 * Listing extractor written for the page format of one store.
 * Stores without one use {@link JsonLdItemListExtractor}.
 */
public interface StoreListingExtractor extends ListingExtractor {

    /** Id of the store this extractor reads, as in EcommerceStore.id(). */
    String storeId();
}
