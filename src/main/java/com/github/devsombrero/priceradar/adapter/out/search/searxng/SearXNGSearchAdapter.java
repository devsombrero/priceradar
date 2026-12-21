package com.github.devsombrero.priceradar.adapter.out.search.searxng;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStoreRegistry;
import com.github.devsombrero.priceradar.adapter.out.scraping.ProductPageScraper;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.concurrent.BoundedParallelRunner;
import com.github.devsombrero.priceradar.adapter.out.search.OfferMerger;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.client.SearXNGClient;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.exception.SearchProviderException;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.mapper.SearXNGResultMapper;
import com.github.devsombrero.priceradar.adapter.out.support.WebUrls;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Searches through SearXNG, limited to the supported e-commerce stores.
 * Runs one query restricted to all stores and, when enabled, one query per
 * store without a search page of its own, so stores that a combined
 * "site:" filter would drown out still return product pages.
 * Product pages of known stores become offers; listing pages of stores with
 * listing support are returned so their products can be extracted.
 * Blogs, unknown sites and other pages are dropped.
 *
 * @throws com.github.devsombrero.priceradar.adapter.out.search.searxng.exception.SearchProviderException
 *         when SearXNG cannot run the search
 */
@Component
@RequiredArgsConstructor
public class SearXNGSearchAdapter {

    private static final String COMBINED_QUERY = "*";
    private static final int MAX_CONCURRENT_QUERIES = 4;
    private static final long QUERIES_TIMEOUT_MILLIS = 15_000;

    private final SearXNGClient searXNGClient;
    private final SearXNGResultMapper resultMapper;
    private final ProductPageScraper productPageScraper;
    private final EcommerceStoreRegistry storeRegistry;
    @Value("${priceradar.search.searxng.max-results:20}")
    private final int maxResults;
    @Value("${priceradar.search.searxng.per-store-queries:true}")
    private final boolean perStoreQueries;

    private final BoundedParallelRunner queryRunner =
            new BoundedParallelRunner(MAX_CONCURRENT_QUERIES, QUERIES_TIMEOUT_MILLIS);

    public SearXNGSearchResult search(String query) {

        List<Map<?, ?>> results = runQueries(query);

        List<StoreResult> productResults = new ArrayList<>();
        Set<String> listingUrls = new LinkedHashSet<>();

        for (Map<?, ?> raw : results) {
            Optional<String> url = resultMapper.extractUrl(raw);

            if (url.isEmpty()) {
                continue;
            }

            Optional<EcommerceStore> productStore = storeRegistry.findProductStore(url.get());

            if (productStore.isPresent()) {
                productResults.add(new StoreResult(raw, url.get(), productStore.get()));
            } else if (storeRegistry.findListingStore(url.get()).isPresent()) {
                // query strings of found listings only carry tracking parameters,
                // and some stores disallow crawling listings with parameters
                listingUrls.add(WebUrls.withoutQuery(url.get()));
            }
        }

        List<String> urlsToScrape = productResults.stream()
                .filter(result -> result.store().pageScrapingAllowed())
                .map(StoreResult::url)
                .distinct()
                .limit(maxResults)
                .toList();

        Map<String, ScrapedProduct> scrapedPages =
                productPageScraper.scrapeAll(urlsToScrape);

        List<ProductSearchResult> offers = new ArrayList<>();

        for (StoreResult productResult : productResults) {

            resultMapper.toProductSearchResult(
                            productResult.raw(),
                            scrapedPages.get(productResult.url()),
                            productResult.store()
                    )
                    .ifPresent(offers::add);

            if (offers.size() >= maxResults) {
                break;
            }
        }

        return new SearXNGSearchResult(offers, List.copyOf(listingUrls), results.size());
    }

    /**
     * Runs the queries in parallel and interleaves their results, combined
     * query first, without repeated URLs. Fails only when every query failed.
     */
    private List<Map<?, ?>> runQueries(String query) {

        Map<String, String> queries = new LinkedHashMap<>();
        queries.put(COMBINED_QUERY, storeRegistry.restrictQuery(query));

        if (perStoreQueries) {
            queries.putAll(storeRegistry.perStoreQueries(query));
        }

        AtomicReference<SearchProviderException> failure = new AtomicReference<>();

        Map<String, List<Map<?, ?>>> resultsByQuery = queryRunner.runAll(queries.keySet(), key -> {
            try {
                return Optional.of(searXNGClient.search(queries.get(key)));
            } catch (SearchProviderException exception) {
                failure.compareAndSet(null, exception);
                return Optional.empty();
            }
        });

        if (resultsByQuery.isEmpty() && failure.get() != null) {
            throw failure.get();
        }

        List<List<Map<?, ?>>> ordered = queries.keySet().stream()
                .filter(resultsByQuery::containsKey)
                .map(resultsByQuery::get)
                .toList();

        Map<Object, Map<?, ?>> unique = new LinkedHashMap<>();

        for (Map<?, ?> raw : OfferMerger.roundRobin(ordered)) {
            Object key = resultMapper.extractUrl(raw).<Object>map(url -> url).orElse(raw);
            unique.putIfAbsent(key, raw);
        }

        return List.copyOf(unique.values());
    }

    private record StoreResult(Map<?, ?> raw, String url, EcommerceStore store) {
    }
}
