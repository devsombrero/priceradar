package com.github.devsombrero.priceradar.adapter.out.support;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;

/**
 * URL helpers shared by the outbound adapters. Every method is null-safe
 * and treats malformed URLs as absent instead of throwing.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class WebUrls {

    /**
     * Parses a URL, ignoring surrounding whitespace.
     * Empty for null, blank or malformed input.
     */
    public static Optional<URI> parse(String url) {

        if (url == null || url.isBlank()) {
            return Optional.empty();
        }

        try {
            return Optional.of(URI.create(url.strip()));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public static boolean isHttp(URI uri) {
        return uri != null
                && ("http".equalsIgnoreCase(uri.getScheme())
                || "https".equalsIgnoreCase(uri.getScheme()));
    }

    /**
     * True for absolute http(s) URLs with a host.
     */
    public static boolean isHttpUrl(String url) {
        return parse(url)
                .filter(uri -> uri.getHost() != null)
                .filter(WebUrls::isHttp)
                .isPresent();
    }

    /**
     * Lower-case host without a leading "www.", e.g. "loja.com.br".
     */
    public static Optional<String> hostWithoutWww(String url) {
        return parse(url)
                .map(URI::getHost)
                .map(host -> host.toLowerCase(Locale.ROOT).replaceFirst("^www\\.", ""));
    }

    /**
     * The URL without query string and fragment; the input itself when it
     * cannot be rebuilt.
     */
    public static String withoutQuery(String url) {
        return parse(url)
                .map(uri -> {
                    try {
                        return new URI(uri.getScheme(), uri.getAuthority(), uri.getPath(), null, null)
                                .toString();
                    } catch (URISyntaxException exception) {
                        return url;
                    }
                })
                .orElse(url);
    }

    /**
     * Key that identifies the same page across URL variations:
     * host without "www.", path without trailing slashes, no query.
     */
    public static String canonicalKey(String url) {
        return parse(url)
                .map(uri -> {
                    String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
                    String path = uri.getPath() == null ? "" : uri.getPath().replaceAll("/+$", "");
                    return host.replaceFirst("^www\\.", "") + path;
                })
                .orElse(url);
    }
}
