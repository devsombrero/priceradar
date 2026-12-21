package com.github.devsombrero.priceradar.adapter.out.ecommerce;

import java.net.URI;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Base class for the adapter of one e-commerce store.
 * Knows the store domains, which URLs are product pages, how to clean
 * search titles and which selectors read the product page.
 */
public abstract class EcommerceStore {

    private final StoreDefinition definition;
    private final List<Pattern> productPathPatterns;
    private final List<Pattern> titleNoisePatterns;

    protected EcommerceStore(StoreDefinition definition) {
        this.definition = definition;
        this.productPathPatterns = compile(definition.productPathRegexes());
        this.titleNoisePatterns = compile(definition.titleNoiseRegexes());
    }

    public String id() {
        return definition.id();
    }

    public String displayName() {
        return definition.displayName();
    }

    public List<String> domains() {
        return definition.domains();
    }

    public boolean pageScrapingAllowed() {
        return definition.pageScrapingAllowed();
    }

    public StoreSelectors selectors() {
        return definition.selectors();
    }

    public boolean matchesHost(String host) {

        if (host == null || host.isBlank()) {
            return false;
        }

        String normalized = host.toLowerCase(Locale.ROOT);

        return definition.domains().stream().anyMatch(domain ->
                normalized.equals(domain) || normalized.endsWith("." + domain));
    }

    public boolean isProductUrl(URI uri) {

        if (uri == null || !matchesHost(uri.getHost())) {
            return false;
        }

        String path = uri.getPath() == null ? "" : uri.getPath();

        return productPathPatterns.stream()
                .anyMatch(pattern -> pattern.matcher(path).find());
    }

    public String cleanTitle(String title) {

        if (title == null) {
            return null;
        }

        String cleaned = title;

        for (Pattern pattern : titleNoisePatterns) {
            cleaned = pattern.matcher(cleaned).replaceAll("");
        }

        cleaned = cleaned.strip();

        return cleaned.isEmpty() ? title.strip() : cleaned;
    }

    public String siteFilter() {
        return searchSites().stream()
                .map(site -> "site:" + site)
                .collect(Collectors.joining(" OR "));
    }

    /**
     * Targets of the search engine site: filter. Defaults to the store domains;
     * stores whose product pages share a path prefix override it, so the
     * search engine returns product pages instead of category pages.
     */
    protected List<String> searchSites() {
        return definition.domains();
    }

    /**
     * URL of the store's own search results page, for stores whose listings
     * can be read. Empty when the store has no listing support.
     */
    public Optional<String> searchPageUrl(String query) {
        return Optional.empty();
    }

    /**
     * True for category or search pages whose product list can be extracted.
     */
    public boolean isListingUrl(URI uri) {
        return false;
    }

    /**
     * "Monitor Gamer 27\"" becomes "monitor-gamer-27".
     */
    protected static String slug(String text) {

        if (text == null) {
            return "";
        }

        String withoutAccents = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");

        return withoutAccents.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+|-+$)", "");
    }

    private static List<Pattern> compile(List<String> regexes) {
        return regexes.stream()
                .map(regex -> Pattern.compile(regex, Pattern.CASE_INSENSITIVE))
                .toList();
    }

    @Override
    public String toString() {
        return id();
    }
}
