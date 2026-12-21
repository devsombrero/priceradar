package com.github.devsombrero.priceradar.adapter.out.scraping;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStoreRegistry;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import com.github.devsombrero.priceradar.adapter.out.scraping.concurrent.BoundedParallelRunner;
import com.github.devsombrero.priceradar.adapter.out.scraping.fetcher.HtmlPageFetcher;
import com.github.devsombrero.priceradar.adapter.out.scraping.listing.JsonLdItemListExtractor;
import com.github.devsombrero.priceradar.adapter.out.scraping.listing.ListingExtractor;
import com.github.devsombrero.priceradar.adapter.out.scraping.listing.StoreListingExtractor;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ListedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.ProductPageParser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Downloads e-commerce pages and extracts product data:
 * product pages (one product) and listing pages (many products).
 * Pages are scraped in parallel on virtual threads, with a concurrency
 * limit and a total time budget per search.
 * Known stores use their own selectors; stores that block automated
 * access are never requested.
 */
@Component
@Slf4j
public class ProductPageScraper {

    private final HtmlPageFetcher htmlPageFetcher;
    private final ProductPageParser productPageParser;
    private final EcommerceStoreRegistry storeRegistry;
    private final Map<String, ListingExtractor> listingExtractors;
    private final ListingExtractor defaultListingExtractor;
    private final boolean enabled;
    private final BoundedParallelRunner parallelRunner;

    public ProductPageScraper(
            HtmlPageFetcher htmlPageFetcher,
            ProductPageParser productPageParser,
            EcommerceStoreRegistry storeRegistry,
            List<StoreListingExtractor> listingExtractors,
            JsonLdItemListExtractor defaultListingExtractor,
            @Value("${priceradar.scraping.enabled:true}") boolean enabled,
            @Value("${priceradar.scraping.max-concurrency:8}") int maxConcurrency,
            @Value("${priceradar.scraping.total-timeout-millis:10000}") long totalTimeoutMillis
    ) {
        this.htmlPageFetcher = htmlPageFetcher;
        this.productPageParser = productPageParser;
        this.storeRegistry = storeRegistry;
        this.listingExtractors = listingExtractors.stream()
                .collect(Collectors.toUnmodifiableMap(
                        StoreListingExtractor::storeId,
                        Function.identity(),
                        (first, second) -> first
                ));
        this.defaultListingExtractor = defaultListingExtractor;
        this.enabled = enabled;
        this.parallelRunner = new BoundedParallelRunner(maxConcurrency, totalTimeoutMillis);
    }

    public Optional<ScrapedProduct> scrape(String url) {

        if (!enabled || url == null) {
            return Optional.empty();
        }

        Optional<EcommerceStore> store = storeRegistry.findByUrl(url);

        if (store.isPresent() && !store.get().pageScrapingAllowed()) {
            return Optional.empty();
        }

        StoreSelectors selectors = store
                .map(EcommerceStore::selectors)
                .orElse(StoreSelectors.NONE);

        try {
            return htmlPageFetcher.fetch(url)
                    .flatMap(document -> productPageParser.parse(document, selectors));
        } catch (RuntimeException exception) {
            LOGGER.debug("Failed to scrape {}: {}", url, exception.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Scrapes every product page and returns the pages that produced data, keyed by URL.
     * Pages that fail or exceed the time budget are left out.
     */
    public Map<String, ScrapedProduct> scrapeAll(Collection<String> urls) {
        return runAll(urls, this::scrape);
    }

    /**
     * Reads the product list of a store listing page, with the store's own
     * extractor or, without one, from its JSON-LD ItemList. The URL is
     * fetched as given: callers drop tracking parameters beforehand.
     */
    public List<ListedProduct> scrapeListing(String url) {

        if (!enabled || url == null) {
            return List.of();
        }

        Optional<EcommerceStore> store = storeRegistry.findByUrl(url);

        if (store.isEmpty() || !store.get().pageScrapingAllowed()) {
            return List.of();
        }

        ListingExtractor extractor =
                listingExtractors.getOrDefault(store.get().id(), defaultListingExtractor);

        try {
            return htmlPageFetcher.fetch(url)
                    .map(extractor::extract)
                    .orElse(List.of());
        } catch (RuntimeException exception) {
            LOGGER.debug("Failed to scrape listing {}: {}", url, exception.getMessage());
            return List.of();
        }
    }

    /**
     * Scrapes every listing page and returns the products found, keyed by listing URL.
     */
    public Map<String, List<ListedProduct>> scrapeListings(Collection<String> urls) {
        return runAll(urls, url -> {
            List<ListedProduct> products = scrapeListing(url);
            return products.isEmpty() ? Optional.empty() : Optional.of(products);
        });
    }

    private <T> Map<String, T> runAll(
            Collection<String> urls,
            Function<String, Optional<T>> task
    ) {
        return enabled ? parallelRunner.runAll(urls, task) : Map.of();
    }
}
