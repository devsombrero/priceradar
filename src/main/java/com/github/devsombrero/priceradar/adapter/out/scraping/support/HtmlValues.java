package com.github.devsombrero.priceradar.adapter.out.scraping.support;

import com.github.devsombrero.priceradar.adapter.out.support.WebUrls;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.jsoup.select.Selector;

import java.net.URI;
import java.util.Locale;

/**
 * Null-safe helpers for values read from HTML pages.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class HtmlValues {

    /**
     * Trimmed value, or null when null or blank.
     */
    public static String clean(String value) {

        if (value == null) {
            return null;
        }

        String stripped = value.strip();

        return stripped.isEmpty() ? null : stripped;
    }

    public static String firstNonNull(String... values) {

        for (String value : values) {
            if (value != null) {
                return value;
            }
        }

        return null;
    }

    /**
     * Upper-case ISO 4217 code, or null when the value is not a 3-letter code.
     */
    public static String normalizeCurrency(String currency) {

        if (currency == null) {
            return null;
        }

        String code = currency.strip().toUpperCase(Locale.ROOT);

        return code.matches("[A-Z]{3}") ? code : null;
    }

    /**
     * Resolves a URL found in the page against the page location.
     * Only http(s) URLs are returned; anything else becomes null.
     */
    public static String absoluteUrl(Document document, String url) {

        if (url == null) {
            return null;
        }

        try {
            URI uri = URI.create(url);

            if (uri.isAbsolute()) {
                return WebUrls.isHttp(uri) ? url : null;
            }

            String location = document.location();

            if (location == null || location.isBlank()) {
                return null;
            }

            URI resolved = URI.create(location).resolve(uri);
            return WebUrls.isHttp(resolved) ? resolved.toString() : null;

        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    /**
     * Like {@link Document#selectFirst(String)}, but an invalid selector matches nothing.
     */
    public static Element selectFirst(Document document, String selector) {
        try {
            return document.selectFirst(selector);
        } catch (Selector.SelectorParseException exception) {
            return null;
        }
    }

    /**
     * Like {@link Document#select(String)}, but an invalid selector matches nothing.
     */
    public static Elements selectAll(Document document, String selector) {
        try {
            return document.select(selector);
        } catch (Selector.SelectorParseException exception) {
            return new Elements();
        }
    }
}
