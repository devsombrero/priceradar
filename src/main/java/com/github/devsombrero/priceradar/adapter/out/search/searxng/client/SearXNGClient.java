package com.github.devsombrero.priceradar.adapter.out.search.searxng.client;

import com.github.devsombrero.priceradar.adapter.out.search.searxng.exception.SearchProviderException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class SearXNGClient {

    private static final String SEARCH_PATH = "/search";
    private static final String RESPONSE_FORMAT = "json";

    private final RestClient restClient;
    private final String language;

    public SearXNGClient(
            RestClient.Builder restClientBuilder,
            @Value("${priceradar.search.searxng.base-url}") String baseUrl,
            @Value("${priceradar.search.searxng.language:pt-BR}") String language
    ) {
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .build();

        this.language = language;
    }

    public List<Map<?, ?>> search(String query) {

        try {
            Map<String, Object> response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path(SEARCH_PATH)
                            .queryParam("q", query)
                            .queryParam("format", RESPONSE_FORMAT)
                            .queryParam("language", language)
                            .build()
                    )
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            return extractResults(response);

        } catch (HttpClientErrorException.TooManyRequests exception) {

            throw new SearchProviderException(
                    "SearXNG rate limit exceeded (HTTP 429)",
                    exception
            );

        } catch (RestClientException exception) {

            throw new SearchProviderException(
                    "Failed to communicate with SearXNG",
                    exception
            );
        }
    }

    private List<Map<?, ?>> extractResults(
            Map<String, Object> response
    ) {

        if (response == null) {
            throw new SearchProviderException(
                    "SearXNG returned an empty response"
            );
        }

        Object rawResults = response.get("results");

        if (!(rawResults instanceof List<?> results)) {
            return List.of();
        }

        return results.stream()
                .filter(Map.class::isInstance)
                .map(item -> (Map<?, ?>) item)
                .collect(Collectors.toUnmodifiableList());
    }
}