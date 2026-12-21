package com.github.devsombrero.priceradar.adapter.out.cache;

import com.github.devsombrero.priceradar.application.port.out.SearchResultCacheOutputPort;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Keeps recent search results in memory, with expiration and a size limit.
 * Results are lost on restart; swap for a persistence adapter when needed.
 */
@Component
public class InMemorySearchResultCacheAdapter implements SearchResultCacheOutputPort {

    private static final int MAX_QUERIES = 200;

    private final Duration timeToLive;
    private final int maxEntries;
    private final Clock clock;
    private final Map<UUID, CachedResult> entries;
    private final Map<String, CachedQuery> queries;

    @Autowired
    public InMemorySearchResultCacheAdapter(
            @Value("${priceradar.cache.search-results.ttl-minutes:30}") long ttlMinutes,
            @Value("${priceradar.cache.search-results.max-entries:2000}") int maxEntries
    ) {
        this(Duration.ofMinutes(ttlMinutes), maxEntries, Clock.systemUTC());
    }

    public InMemorySearchResultCacheAdapter(
            Duration timeToLive,
            int maxEntries,
            Clock clock
    ) {
        this.timeToLive = timeToLive;
        this.maxEntries = Math.max(1, maxEntries);
        this.clock = clock;
        this.entries = new LinkedHashMap<>(16, 0.75f, false) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<UUID, CachedResult> eldest) {
                return size() > InMemorySearchResultCacheAdapter.this.maxEntries;
            }
        };
        this.queries = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, CachedQuery> eldest) {
                return size() > MAX_QUERIES;
            }
        };
    }

    @Override
    public synchronized void saveAll(List<ProductSearchResult> results) {

        if (results == null || results.isEmpty()) {
            return;
        }

        Instant expiresAt = clock.instant().plus(timeToLive);

        for (ProductSearchResult result : results) {
            UUID productId = result.product().getId();

            if (productId != null) {
                entries.remove(productId);
                entries.put(productId, new CachedResult(result, expiresAt));
            }
        }

        removeExpired();
    }

    @Override
    public synchronized Optional<ProductSearchResult> findByProductId(UUID productId) {

        if (productId == null) {
            return Optional.empty();
        }

        CachedResult cached = entries.get(productId);

        if (cached == null) {
            return Optional.empty();
        }

        if (isExpired(cached)) {
            entries.remove(productId);
            return Optional.empty();
        }

        return Optional.of(cached.result());
    }

    @Override
    public synchronized void saveQueryResults(String query, List<ProductSearchResult> results) {

        if (query == null || query.isBlank() || results == null) {
            return;
        }

        queries.put(query, new CachedQuery(List.copyOf(results), clock.instant().plus(timeToLive)));
        saveAll(results);
    }

    @Override
    public synchronized Optional<List<ProductSearchResult>> findQueryResults(String query) {

        if (query == null) {
            return Optional.empty();
        }

        CachedQuery cached = queries.get(query);

        if (cached == null) {
            return Optional.empty();
        }

        if (!clock.instant().isBefore(cached.expiresAt())) {
            queries.remove(query);
            return Optional.empty();
        }

        return Optional.of(cached.results());
    }

    synchronized int size() {
        return entries.size();
    }

    private void removeExpired() {
        entries.values().removeIf(this::isExpired);
    }

    private boolean isExpired(CachedResult cached) {
        return !clock.instant().isBefore(cached.expiresAt());
    }

    private record CachedResult(ProductSearchResult result, Instant expiresAt) {
    }

    private record CachedQuery(List<ProductSearchResult> results, Instant expiresAt) {
    }
}
