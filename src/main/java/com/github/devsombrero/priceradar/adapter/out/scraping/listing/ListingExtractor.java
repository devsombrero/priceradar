package com.github.devsombrero.priceradar.adapter.out.scraping.listing;

import com.github.devsombrero.priceradar.adapter.out.scraping.model.ListedProduct;
import org.jsoup.nodes.Document;

import java.util.List;

/**
 * Reads the product list of a store's category or search page.
 */
public interface ListingExtractor {

    List<ListedProduct> extract(Document document);
}
