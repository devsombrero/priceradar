package com.github.devsombrero.priceradar.adapter.out.search;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStoreRegistry;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.AmazonStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.KabumStore;
import com.github.devsombrero.priceradar.adapter.out.scraping.ProductPageScraper;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ListedProduct;
import com.github.devsombrero.priceradar.adapter.out.search.mapper.ListedProductMapper;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.SearXNGSearchAdapter;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.SearXNGSearchResult;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.exception.SearchProviderException;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.exception.SearchUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static com.github.devsombrero.priceradar.mock.ProductMockData.searchResult;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProductSearchAdapterTest {

    private static final String QUERY = "Monitor Gamer";
    private static final String KABUM_SEARCH = "https://www.kabum.com.br/busca/monitor-gamer";
    private static final String KABUM_CATEGORY = "https://www.kabum.com.br/computadores/monitores";

    @Mock
    private SearXNGSearchAdapter searXNGSearchAdapter;

    @Mock
    private ProductPageScraper productPageScraper;

    private final EcommerceStoreRegistry storeRegistry =
            new EcommerceStoreRegistry(List.of(new KabumStore(), new AmazonStore()), "", true);

    private ProductSearchAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = adapter(100, 6);
        when(searXNGSearchAdapter.search(QUERY))
                .thenReturn(new SearXNGSearchResult(List.of(), List.of(), 0));
        when(productPageScraper.scrapeListings(anyList())).thenReturn(Map.of());
    }

    @Test
    void shouldReadStoreSearchPageAndListingsFoundBySearXNG() {
        when(searXNGSearchAdapter.search(QUERY))
                .thenReturn(new SearXNGSearchResult(List.of(), List.of(KABUM_CATEGORY), 5));

        adapter.search(QUERY);

        verify(productPageScraper).scrapeListings(List.of(KABUM_SEARCH, KABUM_CATEGORY));
    }

    @Test
    void shouldPutSearXNGOffersFirstAndDropDuplicateUrls() {
        ProductSearchResult searxngOffer =
                searchResult("KaBuM!", "https://www.kabum.com.br/produto/1/monitor");
        when(searXNGSearchAdapter.search(QUERY))
                .thenReturn(new SearXNGSearchResult(List.of(searxngOffer), List.of(), 1));
        when(productPageScraper.scrapeListings(anyList())).thenReturn(Map.of(KABUM_SEARCH, List.of(
                listed("https://kabum.com.br/produto/1/monitor/"),
                listed("https://www.kabum.com.br/produto/2/monitor"))));

        List<ProductSearchResult> offers = adapter.search(QUERY);

        assertThat(offers).hasSize(2);
        assertThat(offers.getFirst()).isSameAs(searxngOffer);
        assertThat(offers.get(1).offer().getProductUrl())
                .isEqualTo("https://www.kabum.com.br/produto/2/monitor");
    }

    @Test
    void shouldLimitListingPagesAndOffers() {
        adapter = adapter(10, 1);
        when(searXNGSearchAdapter.search(QUERY))
                .thenReturn(new SearXNGSearchResult(List.of(), List.of(KABUM_CATEGORY), 5));
        when(productPageScraper.scrapeListings(List.of(KABUM_SEARCH))).thenReturn(Map.of(
                KABUM_SEARCH,
                IntStream.range(0, 30)
                        .mapToObj(i -> listed("https://www.kabum.com.br/produto/" + i + "/x"))
                        .toList()));

        assertThat(adapter.search(QUERY)).hasSize(10);
    }

    @Test
    void shouldStillUseStoreListingsWhenSearXNGFails() {
        when(searXNGSearchAdapter.search(QUERY))
                .thenThrow(new SearchProviderException("SearXNG rate limit exceeded (HTTP 429)"));
        when(productPageScraper.scrapeListings(anyList())).thenReturn(Map.of(
                KABUM_SEARCH, List.of(listed("https://www.kabum.com.br/produto/1/x"))));

        assertThat(adapter.search(QUERY)).hasSize(1);
    }

    @Test
    void shouldThrowSearchUnavailableWhenSearXNGFailsAndNothingWasFound() {
        SearchProviderException failure =
                new SearchProviderException("SearXNG rate limit exceeded (HTTP 429)");
        when(searXNGSearchAdapter.search(QUERY)).thenThrow(failure);

        assertThatThrownBy(() -> adapter.search(QUERY))
                .isInstanceOf(SearchUnavailableException.class)
                .hasCause(failure);
    }

    @Test
    void shouldReturnEmptyWhenNothingFound() {
        assertThat(adapter.search(QUERY)).isEmpty();
    }

    private ProductSearchAdapter adapter(int maxOffers, int maxListingPages) {
        return new ProductSearchAdapter(searXNGSearchAdapter, productPageScraper,
                new ListedProductMapper(), storeRegistry, maxOffers, maxListingPages, 1.0);
    }

    private static ListedProduct listed(String url) {
        return new ListedProduct(url, "Monitor", null, null, new BigDecimal("999.90"), "BRL");
    }
}
