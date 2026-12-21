package com.github.devsombrero.priceradar.adapter.out.search;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStoreRegistry;
import com.github.devsombrero.priceradar.adapter.out.scraping.ProductPageScraper;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ListedProduct;
import com.github.devsombrero.priceradar.adapter.out.search.mapper.ListedProductMapper;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.SearXNGSearchAdapter;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.SearXNGSearchResult;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.exception.SearchProviderException;
import com.github.devsombrero.priceradar.application.port.out.SearchProviderOutputPort;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.exception.SearchUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Collects offers from every source:
 * 1. SearXNG results that are product pages of supported stores;
 * 2. listing pages: the stores' own search pages plus the category and
 *    search pages SearXNG returned, each one yielding dozens of products.
 * Offers are de-duplicated by URL and listing products are interleaved by
 * store so a single store does not fill every slot.
 */
@Component
public class ProductSearchAdapter implements SearchProviderOutputPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProductSearchAdapter.class);

    private final SearXNGSearchAdapter searXNGSearchAdapter;
    private final ProductPageScraper productPageScraper;
    private final ListedProductMapper listedProductMapper;
    private final EcommerceStoreRegistry storeRegistry;
    private final int maxOffers;
    private final int maxListingPages;

    public ProductSearchAdapter(
            SearXNGSearchAdapter searXNGSearchAdapter,
            ProductPageScraper productPageScraper,
            ListedProductMapper listedProductMapper,
            EcommerceStoreRegistry storeRegistry,
            @Value("${priceradar.search.max-offers:100}") int maxOffers,
            @Value("${priceradar.scraping.max-listing-pages:6}") int maxListingPages
    ) {
        this.searXNGSearchAdapter = searXNGSearchAdapter;
        this.productPageScraper = productPageScraper;
        this.listedProductMapper = listedProductMapper;
        this.storeRegistry = storeRegistry;
        this.maxOffers = maxOffers;
        this.maxListingPages = maxListingPages;
    }

    @Override
    public List<ProductSearchResult> search(String query) {

        Set<String> listingUrls = new LinkedHashSet<>(storeRegistry.storeSearchPages(query).keySet());
        SearXNGSearchResult searxng = null;
        SearchProviderException searxngFailure = null;

        try {
            searxng = searXNGSearchAdapter.search(query);
            listingUrls.addAll(searxng.listingUrls());
        } catch (SearchProviderException exception) {
            searxngFailure = exception;
            LOGGER.warn("SearXNG search for '{}' failed: {}", query, exception.getMessage());
        }

        List<String> listingsToScrape = listingUrls.stream()
                .limit(maxListingPages)
                .toList();

        Map<String, List<ListedProduct>> listings =
                productPageScraper.scrapeListings(listingsToScrape);

        List<ProductSearchResult> searxngOffers = searxng == null ? List.of() : searxng.offers();
        List<ProductSearchResult> listedOffers = interleaveByStore(listingsToScrape, listings);

        List<ProductSearchResult> offers = deduplicate(searxngOffers, listedOffers);

        LOGGER.info(
                "Search '{}': SearXNG {} results / {} offers, {} of {} listing pages read, "
                        + "{} listed products, {} offers returned",
                query,
                searxng == null ? 0 : searxng.rawResults(),
                searxngOffers.size(),
                listings.size(),
                listingsToScrape.size(),
                listedOffers.size(),
                offers.size()
        );

        if (offers.isEmpty() && searxngFailure != null) {
            throw new SearchUnavailableException(searxngFailure.getMessage(), searxngFailure);
        }

        return offers;
    }

    private List<ProductSearchResult> interleaveByStore(
            List<String> listingUrls,
            Map<String, List<ListedProduct>> listings
    ) {

        Map<String, Deque<ProductSearchResult>> byStore = new LinkedHashMap<>();

        for (String listingUrl : listingUrls) {
            List<ListedProduct> products = listings.get(listingUrl);
            Optional<EcommerceStore> store = storeRegistry.findByUrl(listingUrl);

            if (products == null || store.isEmpty()) {
                continue;
            }

            Deque<ProductSearchResult> queue =
                    byStore.computeIfAbsent(store.get().id(), id -> new ArrayDeque<>());

            for (ListedProduct product : products) {
                listedProductMapper.toProductSearchResult(product, store.get())
                        .ifPresent(queue::add);
            }
        }

        List<ProductSearchResult> interleaved = new ArrayList<>();
        boolean added = true;

        while (added) {
            added = false;
            for (Deque<ProductSearchResult> queue : byStore.values()) {
                ProductSearchResult next = queue.poll();
                if (next != null) {
                    interleaved.add(next);
                    added = true;
                }
            }
        }

        return interleaved;
    }

    private List<ProductSearchResult> deduplicate(
            List<ProductSearchResult> first,
            List<ProductSearchResult> second
    ) {

        Map<String, ProductSearchResult> unique = new LinkedHashMap<>();

        for (List<ProductSearchResult> source : List.of(first, second)) {
            for (ProductSearchResult result : source) {
                unique.putIfAbsent(canonicalUrl(result.offer().getProductUrl()), result);

                if (unique.size() >= maxOffers) {
                    return List.copyOf(unique.values());
                }
            }
        }

        return List.copyOf(unique.values());
    }

    private static String canonicalUrl(String url) {
        try {
            URI uri = URI.create(url.strip());
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            String path = uri.getPath() == null ? "" : uri.getPath().replaceAll("/+$", "");
            return host.replaceFirst("^www\\.", "") + path;
        } catch (IllegalArgumentException exception) {
            return url;
        }
    }
}
