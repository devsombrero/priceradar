package com.github.devsombrero.priceradar.adapter.out.scraping;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStoreRegistry;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import com.github.devsombrero.priceradar.adapter.out.scraping.fetcher.HtmlPageFetcher;
import com.github.devsombrero.priceradar.adapter.out.scraping.listing.ListingExtractor;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ListedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.ProductPageParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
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
public class ProductPageScraper {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProductPageScraper.class);

    private final HtmlPageFetcher htmlPageFetcher;
    private final ProductPageParser productPageParser;
    private final EcommerceStoreRegistry storeRegistry;
    private final Map<String, ListingExtractor> listingExtractors;
    private final boolean enabled;
    private final int maxConcurrency;
    private final long totalTimeoutMillis;

    public ProductPageScraper(
            HtmlPageFetcher htmlPageFetcher,
            ProductPageParser productPageParser,
            EcommerceStoreRegistry storeRegistry,
            List<ListingExtractor> listingExtractors,
            @Value("${priceradar.scraping.enabled:true}") boolean enabled,
            @Value("${priceradar.scraping.max-concurrency:8}") int maxConcurrency,
            @Value("${priceradar.scraping.total-timeout-millis:10000}") long totalTimeoutMillis
    ) {
        this.htmlPageFetcher = htmlPageFetcher;
        this.productPageParser = productPageParser;
        this.storeRegistry = storeRegistry;
        this.listingExtractors = listingExtractors.stream()
                .collect(Collectors.toUnmodifiableMap(
                        ListingExtractor::storeId,
                        Function.identity(),
                        (first, second) -> first
                ));
        this.enabled = enabled;
        this.maxConcurrency = Math.max(1, maxConcurrency);
        this.totalTimeoutMillis = totalTimeoutMillis;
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
     * Reads the product list of a store listing page. The query string is
     * dropped: it only carries tracking parameters, and some stores disallow
     * crawling search pages with parameters.
     */
    public List<ListedProduct> scrapeListing(String url) {

        if (!enabled || url == null) {
            return List.of();
        }

        Optional<EcommerceStore> store = storeRegistry.findByUrl(url);

        if (store.isEmpty() || !store.get().pageScrapingAllowed()) {
            return List.of();
        }

        ListingExtractor extractor = listingExtractors.get(store.get().id());

        if (extractor == null) {
            return List.of();
        }

        try {
            return htmlPageFetcher.fetch(withoutQuery(url))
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

        if (!enabled || urls == null || urls.isEmpty()) {
            return Map.of();
        }

        List<String> uniqueUrls = List.copyOf(new LinkedHashSet<>(urls));
        Semaphore permits = new Semaphore(maxConcurrency);

        List<Callable<Optional<T>>> tasks = uniqueUrls.stream()
                .<Callable<Optional<T>>>map(url -> () -> {
                    permits.acquire();
                    try {
                        return task.apply(url);
                    } finally {
                        permits.release();
                    }
                })
                .toList();

        Map<String, T> scraped = new LinkedHashMap<>();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {

            List<Future<Optional<T>>> futures =
                    executor.invokeAll(tasks, totalTimeoutMillis, TimeUnit.MILLISECONDS);

            for (int index = 0; index < futures.size(); index++) {
                collect(futures.get(index), uniqueUrls.get(index), scraped);
            }

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }

        return Map.copyOf(scraped);
    }

    private <T> void collect(
            Future<Optional<T>> future,
            String url,
            Map<String, T> scraped
    ) throws InterruptedException {

        try {
            future.get().ifPresent(value -> scraped.put(url, value));
        } catch (CancellationException exception) {
            LOGGER.debug("Scraping timed out for {}", url);
        } catch (ExecutionException exception) {
            LOGGER.debug("Scraping failed for {}: {}", url, exception.getMessage());
        }
    }

    private static String withoutQuery(String url) {
        try {
            URI uri = URI.create(url.strip());
            return new URI(uri.getScheme(), uri.getAuthority(), uri.getPath(), null, null).toString();
        } catch (Exception exception) {
            return url;
        }
    }
}
