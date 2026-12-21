package com.github.devsombrero.priceradar.application.usecase;

import com.github.devsombrero.priceradar.application.port.out.ProductPersistenceOutputPort;
import com.github.devsombrero.priceradar.application.port.out.SearchProviderOutputPort;
import com.github.devsombrero.priceradar.application.port.out.SearchResultCacheOutputPort;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchPage;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.exception.InvalidSearchQueryException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static com.github.devsombrero.priceradar.mock.ProductMockData.searchResult;
import static com.github.devsombrero.priceradar.mock.ProductMockData.searchResults;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchProductsUseCaseTest {

    private static final String QUERY = "tv";

    @Mock
    private SearchProviderOutputPort searchProviderOutputPort;

    @Mock
    private SearchResultCacheOutputPort searchResultCacheOutputPort;

    @Mock
    private ProductPersistenceOutputPort productPersistenceOutputPort;

    private SearchProductsUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new SearchProductsUseCase(
                searchProviderOutputPort,
                searchResultCacheOutputPort,
                productPersistenceOutputPort
        );
        lenient().when(productPersistenceOutputPort.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n \t "})
    void shouldThrowWhenQueryIsBlank(String query) {
        assertThatThrownBy(() -> useCase.execute(query))
                .isInstanceOf(InvalidSearchQueryException.class)
                .hasMessage("Search query cannot be empty");

        verify(searchProviderOutputPort, never()).search(anyString());
        verify(searchResultCacheOutputPort, never()).saveAll(anyList());
    }

    @Test
    void shouldNormalizeQueryBeforeSearching() {
        when(searchProviderOutputPort.search("iphone 15 pro"))
                .thenReturn(List.of());

        List<ProductSearchResult> results =
                useCase.execute("  iphone \t 15\n  pro  ");

        assertThat(results).isEmpty();
        verify(searchProviderOutputPort).search("iphone 15 pro");
    }

    @Test
    void shouldThrowWhenProviderReturnsNull() {
        givenProviderReturns(null);

        assertThatThrownBy(() -> useCase.execute(QUERY))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Search provider returned a null result");
    }

    @Test
    void shouldReturnValidResultsPreservingOrder() {
        ProductSearchResult first = searchResult("Store A", "https://a.com/1");
        ProductSearchResult second = searchResult("Store B", "https://b.com/2");
        givenProviderReturns(List.of(first, second));

        assertThat(useCase.execute(QUERY)).containsExactly(first, second);
    }

    @Test
    void shouldCacheReturnedResultsForDetailsPage() {
        ProductSearchResult valid = searchResult("Store A", "https://a.com/1");
        ProductSearchResult invalid = searchResult("Store B", "https://b.com/1");
        invalid.offer().setCurrency(null);
        givenProviderReturns(List.of(valid, invalid));

        List<ProductSearchResult> results = useCase.execute(QUERY);

        verify(searchResultCacheOutputPort).saveAll(results);
        assertThat(results).containsExactly(valid);
    }

    @Test
    void shouldNotCacheWhenProviderFails() {
        givenProviderReturns(null);

        assertThatThrownBy(() -> useCase.execute(QUERY))
                .isInstanceOf(IllegalStateException.class);

        verify(searchResultCacheOutputPort, never()).saveAll(anyList());
    }

    @Test
    void shouldReturnImmutableList() {
        givenProviderReturns(List.of(searchResult()));

        List<ProductSearchResult> results = useCase.execute(QUERY);

        assertThatThrownBy(() -> results.add(searchResult()))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldSkipNullResults() {
        ProductSearchResult valid = searchResult();
        givenProviderReturns(Arrays.asList(null, valid, null));

        assertThat(useCase.execute(QUERY)).containsExactly(valid);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidMutations")
    void shouldSkipInvalidResults(
            String description,
            Consumer<ProductSearchResult> mutation
    ) {
        ProductSearchResult invalid = searchResult("Store A", "https://a.com/1");
        mutation.accept(invalid);
        ProductSearchResult valid = searchResult("Store B", "https://b.com/2");
        givenProviderReturns(List.of(invalid, valid));

        assertThat(useCase.execute(QUERY)).containsExactly(valid);
    }

    static Stream<Arguments> invalidMutations() {
        return Stream.of(
                invalid("null product id and offer product id", r -> {
                    r.product().setId(null);
                    r.offer().setProductId(null);
                }),
                invalid("null offer id", r -> r.offer().setId(null)),
                invalid("offer from another product",
                        r -> r.offer().setProductId(UUID.randomUUID())),
                invalid("null product name", r -> r.product().setName(null)),
                invalid("blank product name", r -> r.product().setName("  ")),
                invalid("null store name", r -> r.offer().setStoreName(null)),
                invalid("blank store name", r -> r.offer().setStoreName(" ")),
                invalid("null product url", r -> r.offer().setProductUrl(null)),
                invalid("blank product url", r -> r.offer().setProductUrl(" ")),
                invalid("null price", r -> r.offer().setCurrentPrice(null)),
                invalid("zero price",
                        r -> r.offer().setCurrentPrice(BigDecimal.ZERO)),
                invalid("negative price",
                        r -> r.offer().setCurrentPrice(new BigDecimal("-1.00"))),
                invalid("null currency", r -> r.offer().setCurrency(null)),
                invalid("blank currency", r -> r.offer().setCurrency(" "))
        );
    }

    @Test
    void shouldDeduplicateByStoreNameIgnoringCaseAndWhitespaceAndUrl() {
        ProductSearchResult first = searchResult("Store A", "https://a.com/1");
        ProductSearchResult sameStoreDifferentCase =
                searchResult("  STORE a ", " https://a.com/1 ");
        ProductSearchResult sameStoreOtherUrl =
                searchResult("Store A", "https://a.com/2");
        givenProviderReturns(
                List.of(first, sameStoreDifferentCase, sameStoreOtherUrl)
        );

        assertThat(useCase.execute(QUERY))
                .containsExactly(first, sameStoreOtherUrl);
    }

    @Test
    void shouldNotTreatUrlCaseAsDuplicate() {
        ProductSearchResult lower = searchResult("Store A", "https://a.com/item");
        ProductSearchResult upper = searchResult("Store A", "https://a.com/ITEM");
        givenProviderReturns(List.of(lower, upper));

        assertThat(useCase.execute(QUERY)).containsExactly(lower, upper);
    }

    @Test
    void shouldLimitResultsToTwenty() {
        List<ProductSearchResult> provided =
                searchResults("Store", "https://s.com/", 0, 30);
        givenProviderReturns(provided);

        assertThat(useCase.execute(QUERY))
                .hasSize(20)
                .containsExactlyElementsOf(provided.subList(0, 20));
    }

    @Test
    void shouldCountOnlyUniqueValidResultsTowardLimit() {
        ProductSearchResult invalid = searchResult("Store", "https://s.com/x");
        invalid.offer().setCurrency(null);
        List<ProductSearchResult> provided = new ArrayList<>();
        provided.add(invalid);
        provided.add(searchResult("Store", "https://s.com/0"));
        provided.addAll(searchResults("Store", "https://s.com/", 0, 25));
        givenProviderReturns(provided);

        List<ProductSearchResult> results = useCase.execute(QUERY);

        assertThat(results).hasSize(20);
        assertThat(results.getFirst().offer().getProductUrl())
                .isEqualTo("https://s.com/0");
        assertThat(results.getLast().offer().getProductUrl())
                .isEqualTo("https://s.com/19");
    }

    private void givenProviderReturns(List<ProductSearchResult> results) {
        when(searchProviderOutputPort.search(QUERY)).thenReturn(results);
    }

    private static Arguments invalid(
            String description,
            Consumer<ProductSearchResult> mutation
    ) {
        return Arguments.of(description, mutation);
    }

    @Test
    void shouldSearchOnceAndServeNextPagesFromCache() {
        List<ProductSearchResult> provided = searchResults("Store", "https://s.com/", 0, 30);
        givenProviderReturns(provided);
        when(searchResultCacheOutputPort.findQueryResults("tv")).thenReturn(Optional.empty());

        ProductSearchPage firstPage = useCase.execute("  tv ", 1, 20);

        assertThat(firstPage.items()).containsExactlyElementsOf(provided.subList(0, 20));
        verify(searchResultCacheOutputPort).saveQueryResults("tv", provided.subList(0, 20));
    }

    @Test
    void shouldServePageFromCacheWithoutSearching() {
        List<ProductSearchResult> cached = searchResults("Store", "https://s.com/", 0, 45);
        when(searchResultCacheOutputPort.findQueryResults("tv")).thenReturn(Optional.of(cached));

        ProductSearchPage page = useCase.execute("tv", 3, 20);

        assertThat(page.items()).containsExactlyElementsOf(cached.subList(40, 45));
        assertThat(page.totalItems()).isEqualTo(45);
        verify(searchProviderOutputPort, never()).search(anyString());
    }

    @Test
    void shouldCollectUpToConfiguredMaximum() {
        useCase = new SearchProductsUseCase(searchProviderOutputPort, searchResultCacheOutputPort, productPersistenceOutputPort, 100);
        givenProviderReturns(searchResults("Store", "https://s.com/", 0, 150));

        assertThat(useCase.execute(QUERY)).hasSize(100);
    }

    @Test
    void shouldNotCacheEmptyQueryResults() {
        givenProviderReturns(List.of());
        when(searchResultCacheOutputPort.findQueryResults("tv")).thenReturn(Optional.empty());

        assertThat(useCase.execute(QUERY, 1, 20).items()).isEmpty();
        verify(searchResultCacheOutputPort, never()).saveQueryResults(anyString(), anyList());
    }

    @Test
    void shouldReturnAndCacheStoredResultsWithDatabaseIds() {
        ProductSearchResult found = searchResult("Store A", "https://a.com/1");
        ProductSearchResult stored = searchResult("Store A", "https://a.com/1");
        givenProviderReturns(List.of(found));
        when(productPersistenceOutputPort.saveAll(List.of(found))).thenReturn(List.of(stored));

        List<ProductSearchResult> results = useCase.execute(QUERY);

        assertThat(results).containsExactly(stored);
        verify(searchResultCacheOutputPort).saveAll(List.of(stored));
    }

    @Test
    void shouldNotStoreWhenNothingWasFound() {
        givenProviderReturns(List.of());

        assertThat(useCase.execute(QUERY)).isEmpty();
        verify(productPersistenceOutputPort, never()).saveAll(anyList());
    }
}
