package com.github.devsombrero.priceradar.adapter.out.search;

import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import org.junit.jupiter.api.Test;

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
}
