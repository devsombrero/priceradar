package com.github.devsombrero.priceradar.adapter.out.cache;

import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static com.github.devsombrero.priceradar.mock.ProductMockData.searchResult;
import static org.assertj.core.api.Assertions.assertThat;

class InMemorySearchResultCacheAdapterTest {

    private static final Duration TTL = Duration.ofMinutes(30);

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-20T12:00:00Z"));

    @Test
    void shouldFindSavedResultByProductId() {
        InMemorySearchResultCacheAdapter cache = cache(10);
        ProductSearchResult result = searchResult();

        cache.saveAll(List.of(result));

        assertThat(cache.findByProductId(result.product().getId())).contains(result);
    }

    @Test
    void shouldReturnEmptyForUnknownOrNullId() {
        InMemorySearchResultCacheAdapter cache = cache(10);

        assertThat(cache.findByProductId(UUID.randomUUID())).isEmpty();
        assertThat(cache.findByProductId(null)).isEmpty();
    }

    @Test
    void shouldExpireResultsAfterTtl() {
        InMemorySearchResultCacheAdapter cache = cache(10);
        ProductSearchResult result = searchResult();
        cache.saveAll(List.of(result));

        clock.advance(TTL.minusSeconds(1));
        assertThat(cache.findByProductId(result.product().getId())).isPresent();

        clock.advance(Duration.ofSeconds(1));
        assertThat(cache.findByProductId(result.product().getId())).isEmpty();
    }

    @Test
    void shouldRenewExpirationWhenSavedAgain() {
        InMemorySearchResultCacheAdapter cache = cache(10);
        ProductSearchResult result = searchResult();
        cache.saveAll(List.of(result));

        clock.advance(Duration.ofMinutes(20));
        cache.saveAll(List.of(result));
        clock.advance(Duration.ofMinutes(20));

        assertThat(cache.findByProductId(result.product().getId())).isPresent();
    }

    @Test
    void shouldEvictOldestEntriesWhenFull() {
        InMemorySearchResultCacheAdapter cache = cache(2);
        ProductSearchResult first = searchResult();
        ProductSearchResult second = searchResult();
        ProductSearchResult third = searchResult();

        cache.saveAll(List.of(first, second));
        cache.saveAll(List.of(third));

        assertThat(cache.size()).isEqualTo(2);
        assertThat(cache.findByProductId(first.product().getId())).isEmpty();
        assertThat(cache.findByProductId(second.product().getId())).isPresent();
        assertThat(cache.findByProductId(third.product().getId())).isPresent();
    }

    @Test
    void shouldRemoveExpiredEntriesOnSave() {
        InMemorySearchResultCacheAdapter cache = cache(10);
        cache.saveAll(List.of(searchResult(), searchResult()));

        clock.advance(TTL);
        cache.saveAll(List.of(searchResult()));

        assertThat(cache.size()).isEqualTo(1);
    }

    @Test
    void shouldIgnoreNullOrEmptyLists() {
        InMemorySearchResultCacheAdapter cache = cache(10);

        cache.saveAll(null);
        cache.saveAll(List.of());

        assertThat(cache.size()).isZero();
    }

    private InMemorySearchResultCacheAdapter cache(int maxEntries) {
        return new InMemorySearchResultCacheAdapter(TTL, maxEntries, clock);
    }

    private static final class MutableClock extends Clock {

        private Instant now;

        private MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Test
    void shouldCacheQueryResultsAndTheirProducts() {
        InMemorySearchResultCacheAdapter cache = cache(10);
        List<ProductSearchResult> results = List.of(searchResult(), searchResult());

        cache.saveQueryResults("monitor", results);

        assertThat(cache.findQueryResults("monitor")).contains(results);
        assertThat(cache.findQueryResults("tv")).isEmpty();
        assertThat(cache.findQueryResults(null)).isEmpty();
        assertThat(cache.findByProductId(results.getFirst().product().getId())).isPresent();
    }

    @Test
    void shouldExpireQueryResultsAfterTtl() {
        InMemorySearchResultCacheAdapter cache = cache(10);
        cache.saveQueryResults("monitor", List.of(searchResult()));

        clock.advance(TTL);

        assertThat(cache.findQueryResults("monitor")).isEmpty();
    }
}
