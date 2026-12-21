package com.github.devsombrero.priceradar.adapter.out.scraping.concurrent;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class BoundedParallelRunnerTest {

    @Test
    void shouldKeepPresentResultsAndDropEmptyAndFailedTasks() {
        BoundedParallelRunner runner = new BoundedParallelRunner(4, 5000);

        Map<String, String> results = runner.runAll(List.of("ok", "vazio", "falha"), key -> {
            if (key.equals("falha")) {
                throw new IllegalStateException("boom");
            }
            return key.equals("ok") ? Optional.of("valor") : Optional.empty();
        });

        assertThat(results).containsExactly(Map.entry("ok", "valor"));
    }

    @Test
    void shouldRunEachDistinctKeyOnce() {
        AtomicInteger calls = new AtomicInteger();

        new BoundedParallelRunner(4, 5000).runAll(List.of("a", "a", "b"), key -> {
            calls.incrementAndGet();
            return Optional.of(key);
        });

        assertThat(calls).hasValue(2);
    }

    @Test
    void shouldLimitConcurrency() {
        AtomicInteger running = new AtomicInteger();
        AtomicInteger peak = new AtomicInteger();

        new BoundedParallelRunner(2, 5000).runAll(List.of("1", "2", "3", "4", "5", "6"), key -> {
            peak.accumulateAndGet(running.incrementAndGet(), Math::max);
            try {
                Thread.sleep(30);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
            running.decrementAndGet();
            return Optional.of(key);
        });

        assertThat(peak.get()).isLessThanOrEqualTo(2);
    }

    @Test
    void shouldDropTasksThatExceedTimeBudget() {
        Map<String, String> results = new BoundedParallelRunner(2, 100).runAll(List.of("rapida", "lenta"), key -> {
            if (key.equals("lenta")) {
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    return Optional.empty();
                }
            }
            return Optional.of(key);
        });

        assertThat(results).containsOnlyKeys("rapida");
    }

    @Test
    void shouldReturnEmptyForNoKeys() {
        BoundedParallelRunner runner = new BoundedParallelRunner(2, 100);

        assertThat(runner.runAll(List.of(), Optional::of)).isEmpty();
        assertThat(runner.runAll(null, Optional::of)).isEmpty();
    }
}
