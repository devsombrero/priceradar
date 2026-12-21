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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Collects offers from every source:
 * 1. SearXNG results that are product pages of supported stores;
 * 2. listing pages: the stores' own search pages plus the category and
 *    search pages SearXNG returned, each one yielding dozens of products.
 * Offers are de-duplicated by page, each store is limited to a share of
 * the results, and stores are interleaved so a store with a large listing
 * (KaBuM! returns 60 products per page) does not fill every page.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class ProductSearchAdapter implements SearchProviderOutputPort {

    private final SearXNGSearchAdapter searXNGSearchAdapter;
    private final ProductPageScraper productPageScraper;
    private final ListedProductMapper listedProductMapper;
    private final EcommerceStoreRegistry storeRegistry;
    @Value("${priceradar.search.max-offers:100}")
    private final int maxOffers;
    @Value("${priceradar.scraping.max-listing-pages:6}")
    private final int maxListingPages;
    @Value("${priceradar.search.max-store-share:0.5}")
    private final double maxStoreShare;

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

        List<ProductSearchResult> offers = OfferMerger.balanceByStore(
                OfferMerger.uniqueByPage(Integer.MAX_VALUE, searxngOffers, listedOffers),
                maxOffersPerStore(),
                maxOffers
        );

        LOGGER.info(
                "Search '{}': SearXNG {} results / {} offers, {} of {} listing pages read, "
                        + "{} listed products, {} offers returned {}",
                query,
                searxng == null ? 0 : searxng.rawResults(),
                searxngOffers.size(),
                listings.size(),
                listingsToScrape.size(),
                listedOffers.size(),
                offers.size(),
                countByStore(offers)
        );

        if (offers.isEmpty() && searxngFailure != null) {
            throw new SearchUnavailableException(searxngFailure.getMessage(), searxngFailure);
        }

        return offers;
    }

    private int maxOffersPerStore() {
        double share = maxStoreShare <= 0 || maxStoreShare > 1 ? 1 : maxStoreShare;
        return Math.max(1, (int) Math.ceil(maxOffers * share));
    }

    private static Map<String, Long> countByStore(List<ProductSearchResult> offers) {
        return offers.stream().collect(Collectors.groupingBy(
                offer -> offer.offer().getStoreName(), LinkedHashMap::new, Collectors.counting()));
    }

    private List<ProductSearchResult> interleaveByStore(
            List<String> listingUrls,
            Map<String, List<ListedProduct>> listings
    ) {

        Map<String, List<ProductSearchResult>> byStore = new LinkedHashMap<>();

        for (String listingUrl : listingUrls) {
            List<ListedProduct> products = listings.get(listingUrl);
            Optional<EcommerceStore> store = storeRegistry.findByUrl(listingUrl);

            if (products == null || store.isEmpty()) {
                continue;
            }

            List<ProductSearchResult> storeOffers =
                    byStore.computeIfAbsent(store.get().id(), id -> new ArrayList<>());

            for (ListedProduct product : products) {
                listedProductMapper.toProductSearchResult(product, store.get())
                        .ifPresent(storeOffers::add);
            }
        }

        return OfferMerger.roundRobin(byStore.values());
    }
}
