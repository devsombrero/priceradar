package com.github.devsombrero.priceradar.adapter.out.scraping;

import com.github.devsombrero.priceradar.adapter.out.scraping.fetcher.HtmlPageFetcher;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.ProductPageParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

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

/**
 * Downloads e-commerce product pages and extracts product data.
 * Pages are scraped in parallel on virtual threads, with a concurrency
 * limit and a total time budget per search.
 */
@Component
public class ProductPageScraper {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProductPageScraper.class);

    private final HtmlPageFetcher htmlPageFetcher;
    private final ProductPageParser productPageParser;
    private final boolean enabled;
    private final int maxConcurrency;
    private final long totalTimeoutMillis;

    public ProductPageScraper(
            HtmlPageFetcher htmlPageFetcher,
            ProductPageParser productPageParser,
            @Value("${priceradar.scraping.enabled:true}") boolean enabled,
            @Value("${priceradar.scraping.max-concurrency:8}") int maxConcurrency,
            @Value("${priceradar.scraping.total-timeout-millis:10000}") long totalTimeoutMillis
    ) {
        this.htmlPageFetcher = htmlPageFetcher;
        this.productPageParser = productPageParser;
        this.enabled = enabled;
        this.maxConcurrency = Math.max(1, maxConcurrency);
        this.totalTimeoutMillis = totalTimeoutMillis;
    }

    public Optional<ScrapedProduct> scrape(String url) {

        if (!enabled || url == null) {
            return Optional.empty();
        }

        try {
            return htmlPageFetcher.fetch(url)
                    .flatMap(productPageParser::parse);
        } catch (RuntimeException exception) {
            LOGGER.debug("Failed to scrape {}: {}", url, exception.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Scrapes every URL and returns the pages that produced data, keyed by URL.
     * Pages that fail or exceed the time budget are left out.
     */
    public Map<String, ScrapedProduct> scrapeAll(Collection<String> urls) {

        if (!enabled || urls == null || urls.isEmpty()) {
            return Map.of();
        }

        List<String> uniqueUrls = List.copyOf(new LinkedHashSet<>(urls));
        Semaphore permits = new Semaphore(maxConcurrency);

        List<Callable<Optional<ScrapedProduct>>> tasks = uniqueUrls.stream()
                .<Callable<Optional<ScrapedProduct>>>map(url -> () -> {
                    permits.acquire();
                    try {
                        return scrape(url);
                    } finally {
                        permits.release();
                    }
                })
                .toList();

        Map<String, ScrapedProduct> scraped = new LinkedHashMap<>();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {

            List<Future<Optional<ScrapedProduct>>> futures =
                    executor.invokeAll(tasks, totalTimeoutMillis, TimeUnit.MILLISECONDS);

            for (int index = 0; index < futures.size(); index++) {
                String url = uniqueUrls.get(index);
                collect(futures.get(index), url, scraped);
            }

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }

        return Map.copyOf(scraped);
    }

    private void collect(
            Future<Optional<ScrapedProduct>> future,
            String url,
            Map<String, ScrapedProduct> scraped
    ) throws InterruptedException {

        try {
            future.get().ifPresent(product -> scraped.put(url, product));
        } catch (CancellationException exception) {
            LOGGER.debug("Scraping timed out for {}", url);
        } catch (ExecutionException exception) {
            LOGGER.debug("Scraping failed for {}: {}", url, exception.getMessage());
        }
    }
}
