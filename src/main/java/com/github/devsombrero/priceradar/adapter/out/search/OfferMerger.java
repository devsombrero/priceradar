package com.github.devsombrero.priceradar.adapter.out.search;

import com.github.devsombrero.priceradar.adapter.out.support.WebUrls;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ordering and de-duplication rules for offers coming from several sources.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class OfferMerger {

    /**
     * Takes one element from each group in turn ("a1 b1 c1 a2 b2 ..."),
     * so a single large group does not fill the start of the list.
     */
    public static <T> List<T> roundRobin(Collection<? extends List<T>> groups) {

        List<Iterator<T>> iterators = groups.stream()
                .map(List::iterator)
                .toList();

        List<T> interleaved = new ArrayList<>();
        boolean added = true;

        while (added) {
            added = false;
            for (Iterator<T> iterator : iterators) {
                if (iterator.hasNext()) {
                    interleaved.add(iterator.next());
                    added = true;
                }
            }
        }

        return interleaved;
    }

    /**
     * Concatenates the sources in order, keeping the first offer for each page
     * (host without "www.", path without trailing slash), up to {@code max} offers.
     */
    @SafeVarargs
    public static List<ProductSearchResult> uniqueByPage(int max, List<ProductSearchResult>... sources) {

        Map<String, ProductSearchResult> unique = new LinkedHashMap<>();

        for (List<ProductSearchResult> source : sources) {
            for (ProductSearchResult result : source) {
                unique.putIfAbsent(WebUrls.canonicalKey(result.offer().getProductUrl()), result);

                if (unique.size() >= max) {
                    return List.copyOf(unique.values());
                }
            }
        }

        return List.copyOf(unique.values());
    }

    /**
     * Mixes the stores: offers are grouped by store (keeping each store's
     * order), each store keeps at most {@code maxPerStore} offers, and the
     * groups are interleaved so every page shows several stores while they
     * still have offers. At most {@code max} offers are returned.
     */
    public static List<ProductSearchResult> balanceByStore(
            List<ProductSearchResult> offers,
            int maxPerStore,
            int max
    ) {

        Map<String, List<ProductSearchResult>> byStore = new LinkedHashMap<>();

        for (ProductSearchResult offer : offers) {
            List<ProductSearchResult> storeOffers = byStore.computeIfAbsent(
                    offer.offer().getStoreName(), store -> new ArrayList<>());

            if (storeOffers.size() < maxPerStore) {
                storeOffers.add(offer);
            }
        }

        List<ProductSearchResult> balanced = roundRobin(byStore.values());

        return List.copyOf(balanced.subList(0, Math.min(max, balanced.size())));
    }
}
