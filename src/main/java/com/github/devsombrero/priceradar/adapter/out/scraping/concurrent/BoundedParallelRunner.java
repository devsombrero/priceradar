package com.github.devsombrero.priceradar.adapter.out.scraping.concurrent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * Runs one task per key on virtual threads, with at most {@code maxConcurrency}
 * tasks at a time and a total time budget. Keys are de-duplicated; tasks that
 * fail, time out or return empty are left out of the result.
 */
public class BoundedParallelRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(BoundedParallelRunner.class);

    private final int maxConcurrency;
    private final long totalTimeoutMillis;

    public BoundedParallelRunner(int maxConcurrency, long totalTimeoutMillis) {
        this.maxConcurrency = Math.max(1, maxConcurrency);
        this.totalTimeoutMillis = totalTimeoutMillis;
    }

    public <T> Map<String, T> runAll(
            Collection<String> keys,
            Function<String, Optional<T>> task
    ) {

        if (keys == null || keys.isEmpty()) {
            return Map.of();
        }

        List<String> uniqueKeys = List.copyOf(new LinkedHashSet<>(keys));
        Semaphore permits = new Semaphore(maxConcurrency);

        List<Callable<Optional<T>>> tasks = uniqueKeys.stream()
                .<Callable<Optional<T>>>map(key -> () -> {
                    permits.acquire();
                    try {
                        return task.apply(key);
                    } finally {
                        permits.release();
                    }
                })
                .toList();

        Map<String, T> results = new LinkedHashMap<>();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {

            List<Future<Optional<T>>> futures =
                    executor.invokeAll(tasks, totalTimeoutMillis, TimeUnit.MILLISECONDS);

            for (int index = 0; index < futures.size(); index++) {
                collect(futures.get(index), uniqueKeys.get(index), results);
            }

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }

        return Map.copyOf(results);
    }

    private <T> void collect(
            Future<Optional<T>> future,
            String key,
            Map<String, T> results
    ) throws InterruptedException {

        try {
            future.get().ifPresent(value -> results.put(key, value));
        } catch (CancellationException exception) {
            LOGGER.debug("Task timed out for {}", key);
        } catch (ExecutionException exception) {
            LOGGER.debug("Task failed for {}: {}", key, exception.getMessage());
        }
    }
}
