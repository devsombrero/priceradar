package com.github.devsombrero.priceradar.domain.dto;

import org.junit.jupiter.api.Test;

import java.util.List;

import static com.github.devsombrero.priceradar.mock.ProductMockData.searchResults;
import static org.assertj.core.api.Assertions.assertThat;

class ProductSearchPageTest {

    private final List<ProductSearchResult> all = searchResults("Store", "https://s.com/", 0, 45);

    @Test
    void shouldSliceRequestedPage() {
        ProductSearchPage page = ProductSearchPage.of(all, 2, 20);

        assertThat(page.items()).containsExactlyElementsOf(all.subList(20, 40));
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.totalItems()).isEqualTo(45);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.hasPrevious()).isTrue();
        assertThat(page.hasNext()).isTrue();
    }

    @Test
    void shouldReturnPartialLastPage() {
        ProductSearchPage page = ProductSearchPage.of(all, 3, 20);

        assertThat(page.items()).hasSize(5);
        assertThat(page.hasNext()).isFalse();
    }

    @Test
    void shouldClampPageOutOfRange() {
        assertThat(ProductSearchPage.of(all, 99, 20).page()).isEqualTo(3);
        assertThat(ProductSearchPage.of(all, -1, 20).page()).isEqualTo(1);
    }

    @Test
    void shouldHandleEmptyResults() {
        ProductSearchPage page = ProductSearchPage.of(List.of(), 2, 20);

        assertThat(page.items()).isEmpty();
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.totalPages()).isZero();
        assertThat(page.hasPrevious()).isFalse();
        assertThat(page.hasNext()).isFalse();
    }
}
