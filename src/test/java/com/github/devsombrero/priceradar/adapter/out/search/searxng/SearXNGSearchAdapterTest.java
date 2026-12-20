package com.github.devsombrero.priceradar.adapter.out.search.searxng;

import com.github.devsombrero.priceradar.adapter.out.search.searxng.client.SearXNGClient;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.exception.SearchProviderException;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.mapper.SearXNGResultMapper;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

import static com.github.devsombrero.priceradar.mock.ProductMockData.searchResult;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearXNGSearchAdapterTest {

    private static final String QUERY = "notebook";
    private static final int MAX_RESULTS = 3;

    @Mock
    private SearXNGClient searXNGClient;

    @Mock
    private SearXNGResultMapper resultMapper;

    private SearXNGSearchAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new SearXNGSearchAdapter(searXNGClient, resultMapper, MAX_RESULTS);
    }

    @Test
    void shouldMapEveryRawResultPreservingOrder() {
        Map<?, ?> rawA = raw("a");
        Map<?, ?> rawB = raw("b");
        ProductSearchResult mappedA = searchResult("Store A", "https://a.com/1");
        ProductSearchResult mappedB = searchResult("Store B", "https://b.com/1");
        givenClientReturns(rawA, rawB);
        when(resultMapper.toProductSearchResult(rawA)).thenReturn(Optional.of(mappedA));
        when(resultMapper.toProductSearchResult(rawB)).thenReturn(Optional.of(mappedB));

        List<ProductSearchResult> results = adapter.search(QUERY);

        assertThat(results).containsExactly(mappedA, mappedB);
        verify(searXNGClient).search(QUERY);
    }

    @Test
    void shouldSkipResultsThatMapperRejects() {
        Map<?, ?> invalid = raw("invalid");
        Map<?, ?> valid = raw("valid");
        ProductSearchResult mapped = searchResult();
        givenClientReturns(invalid, valid);
        when(resultMapper.toProductSearchResult(invalid)).thenReturn(Optional.empty());
        when(resultMapper.toProductSearchResult(valid)).thenReturn(Optional.of(mapped));

        assertThat(adapter.search(QUERY)).containsExactly(mapped);
    }

    @Test
    void shouldReturnEmptyListWhenClientReturnsNoResults() {
        when(searXNGClient.search(QUERY)).thenReturn(List.of());

        assertThat(adapter.search(QUERY)).isEmpty();
        verify(resultMapper, never()).toProductSearchResult(any());
    }

    @Test
    void shouldLimitResultsAndStopMapping() {
        List<Map<?, ?>> raws = IntStream.range(0, 10)
                .<Map<?, ?>>mapToObj(i -> raw("r" + i))
                .toList();
        when(searXNGClient.search(QUERY)).thenReturn(raws);
        when(resultMapper.toProductSearchResult(any()))
                .thenAnswer(invocation -> Optional.of(searchResult()));

        List<ProductSearchResult> results = adapter.search(QUERY);

        assertThat(results).hasSize(MAX_RESULTS);
        verify(resultMapper, times(MAX_RESULTS)).toProductSearchResult(any());
    }

    @Test
    void shouldCountOnlyMappedResultsTowardLimit() {
        List<Map<?, ?>> raws = IntStream.range(0, 10)
                .<Map<?, ?>>mapToObj(i -> raw("r" + i))
                .toList();
        when(searXNGClient.search(QUERY)).thenReturn(raws);
        when(resultMapper.toProductSearchResult(any()))
                .thenAnswer(invocation -> {
                    Map<?, ?> raw = invocation.getArgument(0);
                    int index = Integer.parseInt(((String) raw.get("id")).substring(1));
                    return index % 2 == 0 ? Optional.empty() : Optional.of(searchResult());
                });

        List<ProductSearchResult> results = adapter.search(QUERY);

        assertThat(results).hasSize(MAX_RESULTS);
        verify(resultMapper, times(6)).toProductSearchResult(any());
    }

    @Test
    void shouldReturnImmutableList() {
        Map<?, ?> rawA = raw("a");
        givenClientReturns(rawA);
        when(resultMapper.toProductSearchResult(rawA)).thenReturn(Optional.of(searchResult()));

        List<ProductSearchResult> results = adapter.search(QUERY);

        assertThatThrownBy(() -> results.add(searchResult()))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldPropagateClientException() {
        SearchProviderException failure =
                new SearchProviderException("Failed to communicate with SearXNG");
        when(searXNGClient.search(QUERY)).thenThrow(failure);

        assertThatThrownBy(() -> adapter.search(QUERY)).isSameAs(failure);
        verify(resultMapper, never()).toProductSearchResult(any());
    }

    private void givenClientReturns(Map<?, ?>... raws) {
        when(searXNGClient.search(QUERY)).thenReturn(List.of(raws));
    }

    private static Map<?, ?> raw(String id) {
        return Map.of("id", id);
    }
}
