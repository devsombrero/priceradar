package com.github.devsombrero.priceradar.adapter.out.search;

import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.github.devsombrero.priceradar.mock.ProductMockData.searchResult;
import static com.github.devsombrero.priceradar.mock.ProductMockData.searchResults;
import static org.assertj.core.api.Assertions.assertThat;

class OfferMergerTest {

    @Test
    void shouldInterleaveGroupsInTurn() {
        List<String> interleaved = OfferMerger.roundRobin(List.of(
                List.of("a1", "a2", "a3"),
                List.of("b1"),
                List.of("c1", "c2")
        ));

        assertThat(interleaved).containsExactly("a1", "b1", "c1", "a2", "c2", "a3");
    }

    @Test
    void shouldKeepFirstOfferPerPageAcrossSources() {
        ProductSearchResult first = searchResult("Loja", "https://www.loja.com/p/1");
        ProductSearchResult duplicate = searchResult("Loja", "https://loja.com/p/1/");
        ProductSearchResult other = searchResult("Loja", "https://loja.com/p/2");

        assertThat(OfferMerger.uniqueByPage(10, List.of(first), List.of(duplicate, other)))
                .containsExactly(first, other);
    }

    @Test
    void shouldStopAtMaximum() {
        assertThat(OfferMerger.uniqueByPage(3, searchResults("Loja", "https://loja.com/p/", 0, 10)))
                .hasSize(3);
    }

    @Test
    void shouldCapEachStoreAndInterleaveStores() {
        List<ProductSearchResult> offers = new ArrayList<>(
                searchResults("KaBuM!", "https://kabum.com.br/p/", 0, 10));
        offers.addAll(searchResults("WAZ", "https://waz.com.br/p/", 0, 2));
        offers.addAll(searchResults("Amazon", "https://amazon.com.br/p/", 0, 1));

        List<ProductSearchResult> balanced = OfferMerger.balanceByStore(offers, 3, 100);

        assertThat(balanced).extracting(result -> result.offer().getStoreName())
                .containsExactly("KaBuM!", "WAZ", "Amazon", "KaBuM!", "WAZ", "KaBuM!");
    }

    @Test
    void shouldStopBalancedListAtMaximum() {
        assertThat(OfferMerger.balanceByStore(searchResults("Loja", "https://loja.com/p/", 0, 10), 10, 4))
                .hasSize(4);
    }
}
