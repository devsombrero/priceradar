package com.github.devsombrero.priceradar.adapter.out.search.searxng.client;

import com.github.devsombrero.priceradar.adapter.out.search.searxng.exception.SearchProviderException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

import static com.github.devsombrero.priceradar.mock.SearXNGMockData.BASE_URL;
import static com.github.devsombrero.priceradar.mock.SearXNGMockData.LANGUAGE;
import static com.github.devsombrero.priceradar.mock.SearXNGMockData.SEARCH_RESPONSE_JSON;
import static com.github.devsombrero.priceradar.mock.SearXNGMockData.TITLE;
import static com.github.devsombrero.priceradar.mock.SearXNGMockData.URL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SearXNGClientTest {

    private static final String QUERY = "notebook";
    private static final String SEARCH_URL =
            BASE_URL + "/search?q=notebook&format=json&language=" + LANGUAGE;

    private MockRestServiceServer server;
    private SearXNGClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new SearXNGClient(builder, BASE_URL, LANGUAGE);
    }

    @AfterEach
    void tearDown() {
        server.verify();
    }

    @Test
    void shouldSendGetRequestWithQueryFormatAndLanguage() {
        server.expect(requestTo(SEARCH_URL))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Accept", MediaType.APPLICATION_JSON_VALUE))
                .andRespond(withSuccess("{\"results\": []}", MediaType.APPLICATION_JSON));

        client.search(QUERY);
    }

    @Test
    void shouldEncodeQueryWithSpaces() {
        server.expect(requestTo(
                        BASE_URL + "/search?q=iphone%2015%20pro&format=json&language=" + LANGUAGE))
                .andRespond(withSuccess("{\"results\": []}", MediaType.APPLICATION_JSON));

        client.search("iphone 15 pro");
    }

    @Test
    void shouldReturnResultsFromJsonResponse() {
        givenResponse(SEARCH_RESPONSE_JSON);

        List<Map<?, ?>> results = client.search(QUERY);

        assertThat(results).hasSize(2);
        assertThat(results.getFirst().get("title")).isEqualTo(TITLE);
        assertThat(results.getFirst().get("url")).isEqualTo(URL);
    }

    @Test
    void shouldReturnImmutableList() {
        givenResponse(SEARCH_RESPONSE_JSON);

        List<Map<?, ?>> results = client.search(QUERY);

        assertThatThrownBy(() -> results.add(Map.of()))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldIgnoreResultsThatAreNotObjects() {
        givenResponse("""
                {"results": [{"title": "A"}, "texto", 10, null, [1], {"title": "B"}]}
                """);

        List<Map<?, ?>> results = client.search(QUERY);

        assertThat(results)
                .<Object>extracting(result -> result.get("title"))
                .containsExactly("A", "B");
    }

    @Test
    void shouldReturnEmptyListWhenResultsFieldIsMissing() {
        givenResponse("{\"query\": \"notebook\"}");

        assertThat(client.search(QUERY)).isEmpty();
    }

    @Test
    void shouldReturnEmptyListWhenResultsIsNotArray() {
        givenResponse("{\"results\": {\"title\": \"A\"}}");

        assertThat(client.search(QUERY)).isEmpty();
    }

    @Test
    void shouldReturnEmptyListWhenResultsIsEmpty() {
        givenResponse("{\"results\": []}");

        assertThat(client.search(QUERY)).isEmpty();
    }

    @Test
    void shouldThrowWhenResponseBodyIsEmpty() {
        server.expect(requestTo(SEARCH_URL))
                .andRespond(withSuccess());

        assertThatThrownBy(() -> client.search(QUERY))
                .isInstanceOf(SearchProviderException.class)
                .hasMessage("SearXNG returned an empty response");
    }

    @Test
    void shouldWrapServerErrorInSearchProviderException() {
        server.expect(requestTo(SEARCH_URL))
                .andRespond(withServerError());

        assertThatThrownBy(() -> client.search(QUERY))
                .isInstanceOf(SearchProviderException.class)
                .hasMessage("Failed to communicate with SearXNG")
                .hasCauseInstanceOf(RestClientException.class);
    }

    @Test
    void shouldReportRateLimitWhenSearXNGReturns429() {
        server.expect(requestTo(SEARCH_URL))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertThatThrownBy(() -> client.search(QUERY))
                .isInstanceOf(SearchProviderException.class)
                .hasMessage("SearXNG rate limit exceeded (HTTP 429)")
                .hasCauseInstanceOf(HttpClientErrorException.TooManyRequests.class);
    }

    @Test
    void shouldWrapOtherClientErrorsInSearchProviderException() {
        server.expect(requestTo(SEARCH_URL))
                .andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> client.search(QUERY))
                .isInstanceOf(SearchProviderException.class)
                .hasMessage("Failed to communicate with SearXNG");
    }

    @Test
    void shouldWrapMalformedJsonInSearchProviderException() {
        givenResponse("{ not json");

        assertThatThrownBy(() -> client.search(QUERY))
                .isInstanceOf(SearchProviderException.class)
                .hasMessage("Failed to communicate with SearXNG");
    }

    private void givenResponse(String json) {
        server.expect(requestTo(SEARCH_URL))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    @Test
    void shouldFailWhenNoResultsAndEnginesAreUnavailable() {
        givenResponse("""
                {"results": [], "unresponsive_engines": [
                  ["duckduckgo", "CAPTCHA"], ["google cse", "Suspended: too many requests"]]}
                """);

        assertThatThrownBy(() -> client.search(QUERY))
                .isInstanceOf(SearchProviderException.class)
                .hasMessage("SearXNG engines unavailable: duckduckgo (CAPTCHA), "
                        + "google cse (Suspended: too many requests)");
    }

    @Test
    void shouldReturnResultsEvenWhenSomeEnginesAreUnavailable() {
        givenResponse("""
                {"results": [{"title": "A"}], "unresponsive_engines": [["duckduckgo", "CAPTCHA"]]}
                """);

        assertThat(client.search(QUERY)).hasSize(1);
    }

    @Test
    void shouldReturnEmptyWhenNothingMatchedAndEnginesAnswered() {
        givenResponse("{\"results\": [], \"unresponsive_engines\": []}");

        assertThat(client.search(QUERY)).isEmpty();
    }
}
