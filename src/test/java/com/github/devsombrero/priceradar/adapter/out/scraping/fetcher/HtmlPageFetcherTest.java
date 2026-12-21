package com.github.devsombrero.priceradar.adapter.out.scraping.fetcher;

import com.github.devsombrero.priceradar.adapter.out.scraping.security.UrlSafetyValidator;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;

import static com.github.devsombrero.priceradar.mock.ProductPageMockData.JSON_LD_PAGE;
import static org.assertj.core.api.Assertions.assertThat;

class HtmlPageFetcherTest {

    private static final String USER_AGENT = "PriceRadarBot/Test";
    private static final int TIMEOUT_MILLIS = 2000;
    private static final int MAX_BODY_SIZE = 1024 * 1024;
    private static final int MAX_REDIRECTS = 2;

    private HttpServer server;
    private String baseUrl;
    private final AtomicReference<String> receivedUserAgent = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        server.createContext("/produto", exchange -> {
            receivedUserAgent.set(exchange.getRequestHeaders().getFirst("User-Agent"));
            respond(exchange, 200, "text/html; charset=utf-8", JSON_LD_PAGE);
        });
        server.createContext("/redirect", exchange -> redirect(exchange, "/produto"));
        server.createContext("/redirect-loop", exchange -> redirect(exchange, "/redirect-loop"));
        server.createContext("/redirect-internal",
                exchange -> redirect(exchange, "http://169.254.169.254/latest/meta-data"));
        server.createContext("/redirect-empty", exchange -> {
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/not-found",
                exchange -> respond(exchange, 404, "text/html", "<html>404</html>"));
        server.createContext("/server-error",
                exchange -> respond(exchange, 500, "text/html", "<html>500</html>"));
        server.createContext("/image",
                exchange -> respond(exchange, 200, "image/png", "png-bytes"));

        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void shouldFetchAndParseHtmlPage() {
        Optional<Document> document = fetcher(url -> true).fetch(baseUrl + "/produto");

        assertThat(document).isPresent();
        assertThat(document.get().select("script[type=application/ld+json]")).hasSize(1);
        assertThat(document.get().location()).isEqualTo(baseUrl + "/produto");
    }

    @Test
    void shouldSendConfiguredUserAgent() {
        fetcher(url -> true).fetch(baseUrl + "/produto");

        assertThat(receivedUserAgent.get()).isEqualTo(USER_AGENT);
    }

    @Test
    void shouldFollowRedirect() {
        Optional<Document> document = fetcher(url -> true).fetch(baseUrl + "/redirect");

        assertThat(document).isPresent();
        assertThat(document.get().location()).isEqualTo(baseUrl + "/produto");
    }

    @Test
    void shouldStopAfterMaxRedirects() {
        assertThat(fetcher(url -> true).fetch(baseUrl + "/redirect-loop")).isEmpty();
    }

    @Test
    void shouldValidateEveryRedirectTarget() {
        Predicate<String> allowOnlyTestServer = url -> url.startsWith(baseUrl);

        assertThat(fetcher(allowOnlyTestServer).fetch(baseUrl + "/redirect-internal"))
                .isEmpty();
    }

    @Test
    void shouldReturnEmptyWhenRedirectHasNoLocation() {
        assertThat(fetcher(url -> true).fetch(baseUrl + "/redirect-empty")).isEmpty();
    }

    @Test
    void shouldNotRequestUnsafeUrl() {
        assertThat(fetcher(url -> false).fetch(baseUrl + "/produto")).isEmpty();
        assertThat(receivedUserAgent.get()).isNull();
    }

    @Test
    void shouldReturnEmptyOnHttpError() {
        HtmlPageFetcher fetcher = fetcher(url -> true);

        assertThat(fetcher.fetch(baseUrl + "/not-found")).isEmpty();
        assertThat(fetcher.fetch(baseUrl + "/server-error")).isEmpty();
    }

    @Test
    void shouldReturnEmptyForNonHtmlContent() {
        assertThat(fetcher(url -> true).fetch(baseUrl + "/image")).isEmpty();
    }

    @Test
    void shouldReturnEmptyWhenServerIsUnreachable() {
        server.stop(0);

        assertThat(fetcher(url -> true).fetch(baseUrl + "/produto")).isEmpty();
    }

    private HtmlPageFetcher fetcher(Predicate<String> isSafe) {
        UrlSafetyValidator validator = new UrlSafetyValidator() {
            @Override
            public boolean isSafe(String url) {
                return isSafe.test(url);
            }
        };

        return new HtmlPageFetcher(
                validator,
                USER_AGENT,
                TIMEOUT_MILLIS,
                MAX_BODY_SIZE,
                MAX_REDIRECTS
        );
    }

    private static void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().add("Location", location);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    private static void respond(
            HttpExchange exchange,
            int status,
            String contentType,
            String body
    ) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
