package com.github.devsombrero.priceradar.adapter.out.search.searxng;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStoreRegistry;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.AmazonStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.KabumStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.MercadoLivreStore;
import com.github.devsombrero.priceradar.adapter.out.scraping.ProductPageScraper;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.client.SearXNGClient;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.exception.SearchProviderException;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.mapper.SearXNGResultMapper;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

import static com.github.devsombrero.priceradar.mock.ProductMockData.searchResult;
import static com.github.devsombrero.priceradar.mock.ProductPageMockData.scrapedProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SearXNGSearchAdapterTest {

    private static final String QUERY = "monitor";
    private static final int MAX_RESULTS = 3;

    private static final EcommerceStore KABUM = new KabumStore();
    private static final EcommerceStore AMAZON = new AmazonStore();
    private static final EcommerceStore MERCADO_LIVRE = new MercadoLivreStore();

    @Mock
    private SearXNGClient searXNGClient;

    @Mock
    private SearXNGResultMapper resultMapper;

    @Mock
    private ProductPageScraper productPageScraper;

    private final EcommerceStoreRegistry storeRegistry =
            new EcommerceStoreRegistry(List.of(KABUM, AMAZON, MERCADO_LIVRE), "", true);

    private SearXNGSearchAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new SearXNGSearchAdapter(
                searXNGClient, resultMapper, productPageScraper, storeRegistry, MAX_RESULTS, false);

        when(resultMapper.extractUrl(any())).thenAnswer(invocation -> {
            Map<?, ?> raw = invocation.getArgument(0);
            return Optional.ofNullable((String) raw.get("url"));
        });
        when(productPageScraper.scrapeAll(anyList())).thenReturn(Map.of());
        when(searXNGClient.search(anyString())).thenReturn(List.of());
    }

    @Test
    void shouldRestrictSearchToSupportedStores() {
        adapter.search(QUERY);

        verify(searXNGClient).search(
                "monitor site:kabum.com.br/produto OR site:amazon.com.br/dp");
    }

    @Test
    void shouldKeepOnlyProductPagesOfSupportedStores() {
        Map<?, ?> kabumProduct = raw(kabum(1));
        Map<?, ?> kabumCategory = raw("https://www.kabum.com.br/computadores/monitores");
        Map<?, ?> unknownStore = raw("https://www.loja-qualquer.com.br/produto/1");
        Map<?, ?> blog = raw("https://www.magazineluiza.com.br/blog-da-lu/c/monitor/1");
        ProductSearchResult mapped = searchResult();
        givenClientReturns(kabumProduct, kabumCategory, unknownStore, blog);
        when(resultMapper.toProductSearchResult(kabumProduct, null, KABUM))
                .thenReturn(Optional.of(mapped));

        SearXNGSearchResult result = adapter.search(QUERY);

        assertThat(result.offers()).containsExactly(mapped);
        assertThat(result.listingUrls())
                .containsExactly("https://www.kabum.com.br/computadores/monitores");
        assertThat(result.rawResults()).isEqualTo(4);
        verify(resultMapper, times(1)).toProductSearchResult(any(), any(), any());
    }

    @Test
    void shouldPassOwningStoreToMapper() {
        Map<?, ?> amazonProduct = raw(amazon("B0DF2WSGF6"));
        givenClientReturns(amazonProduct);
        when(resultMapper.toProductSearchResult(amazonProduct, null, AMAZON))
                .thenReturn(Optional.of(searchResult()));

        assertThat(adapter.search(QUERY).offers()).hasSize(1);
        verify(resultMapper).toProductSearchResult(amazonProduct, null, AMAZON);
    }

    @Test
    void shouldScrapeOnlyStoresThatAllowIt() {
        String mercadoLivreUrl = "https://www.mercadolivre.com.br/monitor/p/MLB46560669";
        givenClientReturns(raw(kabum(1)), raw(mercadoLivreUrl), raw(amazon("B0DF2WSGF6")));
        when(resultMapper.toProductSearchResult(any(), any(), any())).thenReturn(Optional.empty());

        adapter.search(QUERY);

        verify(productPageScraper).scrapeAll(List.of(kabum(1), amazon("B0DF2WSGF6")));
    }

    @Test
    void shouldPassScrapedPageDataToMapper() {
        Map<?, ?> kabumA = raw(kabum(1));
        Map<?, ?> kabumB = raw(kabum(2));
        ScrapedProduct page = scrapedProduct();
        givenClientReturns(kabumA, kabumB);
        when(productPageScraper.scrapeAll(List.of(kabum(1), kabum(2))))
                .thenReturn(Map.of(kabum(1), page));
        when(resultMapper.toProductSearchResult(kabumA, page, KABUM))
                .thenReturn(Optional.of(searchResult()));
        when(resultMapper.toProductSearchResult(kabumB, null, KABUM))
                .thenReturn(Optional.of(searchResult()));

        assertThat(adapter.search(QUERY).offers()).hasSize(2);
    }

    @Test
    void shouldScrapeDistinctUrlsUpToMaxResults() {
        List<Map<?, ?>> raws = new ArrayList<>();
        raws.add(raw(kabum(0)));
        raws.add(raw(kabum(0)));
        IntStream.range(1, 6).forEach(i -> raws.add(raw(kabum(i))));
        when(searXNGClient.search(anyString())).thenReturn(raws);
        when(resultMapper.toProductSearchResult(any(), any(), any())).thenReturn(Optional.empty());

        adapter.search(QUERY);

        verify(productPageScraper).scrapeAll(List.of(kabum(0), kabum(1), kabum(2)));
    }

    @Test
    void shouldLimitResultsAndStopMapping() {
        List<Map<?, ?>> raws = IntStream.range(0, 10)
                .<Map<?, ?>>mapToObj(i -> raw(kabum(i)))
                .toList();
        when(searXNGClient.search(anyString())).thenReturn(raws);
        when(resultMapper.toProductSearchResult(any(), isNull(), any()))
                .thenAnswer(invocation -> Optional.of(searchResult()));

        assertThat(adapter.search(QUERY).offers()).hasSize(MAX_RESULTS);
        verify(resultMapper, times(MAX_RESULTS)).toProductSearchResult(any(), any(), any());
    }

    @Test
    void shouldReturnEmptyListWhenNoResults() {
        assertThat(adapter.search(QUERY).offers()).isEmpty();
        verify(resultMapper, never()).toProductSearchResult(any(), any(), any());
    }

    @Test
    void shouldReturnImmutableList() {
        Map<?, ?> kabumProduct = raw(kabum(1));
        givenClientReturns(kabumProduct);
        when(resultMapper.toProductSearchResult(kabumProduct, null, KABUM))
                .thenReturn(Optional.of(searchResult()));

        List<ProductSearchResult> results = adapter.search(QUERY).offers();

        assertThatThrownBy(() -> results.add(searchResult()))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldPropagateClientFailure() {
        SearchProviderException failure =
                new SearchProviderException("SearXNG engines unavailable: duckduckgo (CAPTCHA)");
        when(searXNGClient.search(anyString())).thenThrow(failure);

        assertThatThrownBy(() -> adapter.search(QUERY)).isSameAs(failure);
        verify(productPageScraper, never()).scrapeAll(any());
    }

    @Test
    void shouldAddOneQueryPerStoreWithoutSearchPageAndMergeResults() {
        SearXNGSearchAdapter perStoreAdapter = new SearXNGSearchAdapter(
                searXNGClient, resultMapper, productPageScraper, storeRegistry, MAX_RESULTS, true);
        when(searXNGClient.search("monitor site:kabum.com.br/produto OR site:amazon.com.br/dp"))
                .thenReturn(List.of(raw(kabum(1)), raw(kabum(2))));
        when(searXNGClient.search("monitor site:amazon.com.br/dp"))
                .thenReturn(List.of(raw(amazon("B0DF2WSGF6")), raw(kabum(1))));
        when(resultMapper.toProductSearchResult(any(), any(), any())).thenReturn(Optional.empty());

        SearXNGSearchResult result = perStoreAdapter.search(QUERY);

        verify(productPageScraper).scrapeAll(List.of(kabum(1), amazon("B0DF2WSGF6"), kabum(2)));
        assertThat(result.rawResults()).isEqualTo(3);
    }

    @Test
    void shouldKeepResultsOfQueriesThatSucceeded() {
        SearXNGSearchAdapter perStoreAdapter = new SearXNGSearchAdapter(
                searXNGClient, resultMapper, productPageScraper, storeRegistry, MAX_RESULTS, true);
        when(searXNGClient.search("monitor site:kabum.com.br/produto OR site:amazon.com.br/dp"))
                .thenThrow(new SearchProviderException("rate limited"));
        when(searXNGClient.search("monitor site:amazon.com.br/dp"))
                .thenReturn(List.of(raw(amazon("B0DF2WSGF6"))));
        when(resultMapper.toProductSearchResult(any(), any(), any())).thenReturn(Optional.of(searchResult()));

        assertThat(perStoreAdapter.search(QUERY).offers()).hasSize(1);
    }

    private void givenClientReturns(Map<?, ?>... raws) {
        when(searXNGClient.search(anyString())).thenReturn(List.of(raws));
    }

    private static Map<?, ?> raw(String url) {
        return Map.of("url", url);
    }

    private static String kabum(int id) {
        return "https://www.kabum.com.br/produto/" + (1000 + id) + "/monitor";
    }

    private static String amazon(String asin) {
        return "https://www.amazon.com.br/Monitor/dp/" + asin;
    }
}
