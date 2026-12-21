package com.github.devsombrero.priceradar.adapter.out.search.searxng;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStoreRegistry;
import com.github.devsombrero.priceradar.adapter.out.scraping.ProductPageScraper;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.client.SearXNGClient;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.mapper.SearXNGResultMapper;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Searches through SearXNG, limited to the supported e-commerce stores.
 * Product pages of known stores become offers; listing pages of stores with
 * listing support are returned so their products can be extracted.
 * Blogs, unknown sites and other pages are dropped.
 *
 * @throws com.github.devsombrero.priceradar.adapter.out.search.searxng.exception.SearchProviderException
 *         when SearXNG cannot run the search
 */
@Component
public class SearXNGSearchAdapter {

    private final SearXNGClient searXNGClient;
    private final SearXNGResultMapper resultMapper;
    private final ProductPageScraper productPageScraper;
    private final EcommerceStoreRegistry storeRegistry;
    private final int maxResults;

    public SearXNGSearchAdapter(
            SearXNGClient searXNGClient,
            SearXNGResultMapper resultMapper,
            ProductPageScraper productPageScraper,
            EcommerceStoreRegistry storeRegistry,
            @Value("${priceradar.search.searxng.max-results:20}") int maxResults
    ) {
        this.searXNGClient = searXNGClient;
        this.resultMapper = resultMapper;
        this.productPageScraper = productPageScraper;
        this.storeRegistry = storeRegistry;
        this.maxResults = maxResults;
    }

    public SearXNGSearchResult search(String query) {

        List<Map<?, ?>> results =
                searXNGClient.search(storeRegistry.restrictQuery(query));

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
                listingUrls.add(url.get());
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

    private record StoreResult(Map<?, ?> raw, String url, EcommerceStore store) {
    }
}
