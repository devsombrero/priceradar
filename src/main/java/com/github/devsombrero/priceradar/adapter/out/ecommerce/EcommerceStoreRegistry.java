package com.github.devsombrero.priceradar.adapter.out.ecommerce;

import com.github.devsombrero.priceradar.adapter.out.support.WebUrls;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

/**
 * The e-commerce stores the search is limited to.
 * Stores can be turned off with priceradar.ecommerce.enabled-stores.
 * Stores that block page scraping have no price source (their search
 * snippets rarely carry prices), so by default they are left out of the
 * search engine filter and do not take result slots.
 */
@Component
public class EcommerceStoreRegistry {

    private final List<EcommerceStore> stores;
    private final boolean siteFilterEnabled;
    private final boolean searchBlockedStores;

    public EcommerceStoreRegistry(
            List<EcommerceStore> availableStores,
            String enabledStores,
            boolean siteFilterEnabled
    ) {
        this(availableStores, enabledStores, siteFilterEnabled, false);
    }

    @Autowired
    public EcommerceStoreRegistry(
            List<EcommerceStore> availableStores,
            @Value("${priceradar.ecommerce.enabled-stores:}") String enabledStores,
            @Value("${priceradar.ecommerce.site-filter-enabled:true}") boolean siteFilterEnabled,
            @Value("${priceradar.ecommerce.search-blocked-stores:false}") boolean searchBlockedStores
    ) {
        Set<String> enabledIds = parseIds(enabledStores);

        this.stores = availableStores.stream()
                .filter(store -> enabledIds.isEmpty() || enabledIds.contains(store.id()))
                .toList();
        this.siteFilterEnabled = siteFilterEnabled;
        this.searchBlockedStores = searchBlockedStores;
    }

    public List<EcommerceStore> stores() {
        return stores;
    }

    public Optional<EcommerceStore> findByUrl(String url) {
        return findStore(url, (store, uri) -> store.matchesHost(uri.getHost()));
    }

    /**
     * Returns the store when the URL is a product page of a supported store.
     */
    public Optional<EcommerceStore> findProductStore(String url) {
        return findStore(url, EcommerceStore::isProductUrl);
    }

    /**
     * Returns the store when the URL is a listing (category / search) page
     * that the store can extract products from.
     */
    public Optional<EcommerceStore> findListingStore(String url) {
        return findStore(url, (store, uri) -> store.pageScrapingAllowed() && store.isListingUrl(uri));
    }

    private Optional<EcommerceStore> findStore(
            String url,
            BiPredicate<EcommerceStore, URI> matches
    ) {
        return WebUrls.parse(url)
                .flatMap(uri -> stores.stream()
                        .filter(store -> matches.test(store, uri))
                        .findFirst());
    }

    /**
     * Search pages of every enabled store that has listing support, keyed by URL.
     */
    public Map<String, EcommerceStore> storeSearchPages(String query) {

        Map<String, EcommerceStore> pages = new LinkedHashMap<>();

        for (EcommerceStore store : stores) {
            if (store.pageScrapingAllowed()) {
                store.searchPageUrl(query).ifPresent(url -> pages.put(url, store));
            }
        }

        return pages;
    }

    /**
     * Restricts a search engine query to the supported store domains.
     */
    public String restrictQuery(String query) {

        List<EcommerceStore> searchable = searchableStores();

        if (!siteFilterEnabled || searchable.isEmpty()) {
            return query;
        }

        String filter = searchable.stream()
                .map(EcommerceStore::siteFilter)
                .collect(Collectors.joining(" OR "));

        return query + " " + filter;
    }

    /**
     * One search engine query per searchable store that has no search page
     * of its own, e.g. "monitor site:amazon.com.br/dp". Stores with a search
     * page already contribute their listing directly. Keyed by store id.
     */
    public Map<String, String> perStoreQueries(String query) {

        Map<String, String> queries = new LinkedHashMap<>();

        for (EcommerceStore store : searchableStores()) {
            if (store.searchPageUrl(query).isEmpty()) {
                queries.put(store.id(), query + " " + store.siteFilter());
            }
        }

        return queries;
    }

    /**
     * Stores included in the search engine filter.
     */
    public List<EcommerceStore> searchableStores() {
        return stores.stream()
                .filter(store -> searchBlockedStores || store.pageScrapingAllowed())
                .toList();
    }

    private static Set<String> parseIds(String ids) {

        if (ids == null || ids.isBlank()) {
            return Set.of();
        }

        return Arrays.stream(ids.split(","))
                .map(id -> id.strip().toLowerCase(Locale.ROOT))
                .filter(id -> !id.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }
}
