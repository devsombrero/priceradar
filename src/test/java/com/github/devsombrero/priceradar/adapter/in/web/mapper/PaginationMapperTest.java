package com.github.devsombrero.priceradar.adapter.in.web.mapper;

import com.github.devsombrero.priceradar.adapter.in.web.dto.PageLinkView;
import com.github.devsombrero.priceradar.adapter.in.web.dto.PaginationView;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchPage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.github.devsombrero.priceradar.mock.ProductMockData.searchResults;
import static org.assertj.core.api.Assertions.assertThat;

class PaginationMapperTest {

    private final PaginationMapper mapper = new PaginationMapper();

    @Test
    void shouldShowWindowAroundCurrentPageWithGaps() {
        PaginationView view = view(240, 6);

        assertThat(labels(view.getLinks()))
                .containsExactly("1", "…", "4", "5", "[6]", "7", "8", "…", "12");
        assertThat(view.getPreviousUrl()).isEqualTo("/search?q=tv&page=5");
        assertThat(view.getNextUrl()).isEqualTo("/search?q=tv&page=7");
        assertThat(view.getFirstItem()).isEqualTo(101);
        assertThat(view.getLastItem()).isEqualTo(120);
    }

    @Test
    void shouldNotAddGapNextToFirstOrLastPage() {
        assertThat(labels(view(100, 3).getLinks())).containsExactly("1", "2", "[3]", "4", "5");
        assertThat(labels(view(120, 4).getLinks())).containsExactly("1", "2", "3", "[4]", "5", "6");
    }

    @Test
    void shouldDisablePreviousOnFirstPageAndNextOnLastPage() {
        PaginationView first = view(45, 1);
        PaginationView last = view(45, 3);

        assertThat(first.isHasPrevious()).isFalse();
        assertThat(first.getPreviousUrl()).isNull();
        assertThat(last.isHasNext()).isFalse();
        assertThat(last.getLastItem()).isEqualTo(45);
    }

    @Test
    void shouldHandleEmptyResults() {
        PaginationView view = view(0, 1);

        assertThat(view.isMultiplePages()).isFalse();
        assertThat(view.getFirstItem()).isZero();
        assertThat(view.getLastItem()).isZero();
        assertThat(view.getLinks()).isEmpty();
    }

    private PaginationView view(int totalItems, int page) {
        return mapper.toPaginationView(
                ProductSearchPage.of(searchResults("Loja", "https://loja.com/p/", 0, totalItems), page, 20),
                "tv");
    }

    private static List<String> labels(List<PageLinkView> links) {
        return links.stream()
                .map(link -> link.isGap() ? "…" : link.isCurrent() ? "[" + link.getNumber() + "]" : String.valueOf(link.getNumber()))
                .toList();
    }
}
