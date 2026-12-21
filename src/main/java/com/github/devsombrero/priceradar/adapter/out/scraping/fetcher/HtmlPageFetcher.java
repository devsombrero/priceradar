package com.github.devsombrero.priceradar.adapter.out.scraping.fetcher;

import com.github.devsombrero.priceradar.adapter.out.scraping.security.UrlSafetyValidator;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.util.Optional;

@Component
public class HtmlPageFetcher {

    private static final Logger LOGGER = LoggerFactory.getLogger(HtmlPageFetcher.class);

    private final UrlSafetyValidator urlSafetyValidator;
    private final String userAgent;
    private final int timeoutMillis;
    private final int maxBodySizeBytes;
    private final int maxRedirects;

    public HtmlPageFetcher(
            UrlSafetyValidator urlSafetyValidator,
            @Value("${priceradar.scraping.user-agent:Mozilla/5.0 (compatible; PriceRadarBot/1.0)}") String userAgent,
            @Value("${priceradar.scraping.timeout-millis:5000}") int timeoutMillis,
            @Value("${priceradar.scraping.max-body-size-bytes:3145728}") int maxBodySizeBytes,
            @Value("${priceradar.scraping.max-redirects:3}") int maxRedirects
    ) {
        this.urlSafetyValidator = urlSafetyValidator;
        this.userAgent = userAgent;
        this.timeoutMillis = timeoutMillis;
        this.maxBodySizeBytes = maxBodySizeBytes;
        this.maxRedirects = maxRedirects;
    }

    public Optional<Document> fetch(String url) {

        String currentUrl = url;

        try {
            for (int redirects = 0; redirects <= maxRedirects; redirects++) {

                if (!urlSafetyValidator.isSafe(currentUrl)) {
                    LOGGER.debug("Blocked unsafe URL: {}", currentUrl);
                    return Optional.empty();
                }

                Connection.Response response = execute(currentUrl);
                int status = response.statusCode();

                if (isRedirect(status)) {
                    String location = response.header("Location");

                    if (location == null || location.isBlank()) {
                        return Optional.empty();
                    }

                    currentUrl = URI.create(currentUrl)
                            .resolve(location.strip())
                            .toString();
                    continue;
                }

                if (status < 200 || status >= 300) {
                    LOGGER.debug("Page {} returned HTTP {}", currentUrl, status);
                    return Optional.empty();
                }

                return Optional.of(response.parse());
            }

            LOGGER.debug("Too many redirects for {}", url);
            return Optional.empty();

        } catch (IOException | UncheckedIOException | IllegalArgumentException exception) {
            LOGGER.debug("Failed to fetch {}: {}", currentUrl, exception.getMessage());
            return Optional.empty();
        }
    }

    private Connection.Response execute(String url) throws IOException {
        return Jsoup.connect(url)
                .userAgent(userAgent)
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.5")
                .timeout(timeoutMillis)
                .maxBodySize(maxBodySizeBytes)
                .followRedirects(false)
                .ignoreHttpErrors(true)
                .method(Connection.Method.GET)
                .execute();
    }

    private boolean isRedirect(int status) {
        return status == 301
                || status == 302
                || status == 303
                || status == 307
                || status == 308;
    }
}
