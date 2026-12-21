package com.github.devsombrero.priceradar.adapter.out.ecommerce;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

/**
 * Store built on VTEX IO. Its full-text search page
 * ("/{term}?_q={term}&amp;map=ft") renders the results as a JSON-LD ItemList,
 * so no store-specific listing extractor is needed.
 */
public abstract class VtexStore extends EcommerceStore {

    private final String baseUrl;

    protected VtexStore(StoreDefinition definition, String baseUrl) {
        super(definition);
        this.baseUrl = baseUrl;
    }

    /**
     * The term is lower-cased: some VTEX robots.txt files disallow URLs
     * containing upper-case parameter names such as "PS".
     */
    @Override
    public Optional<String> searchPageUrl(String query) {

        if (query == null || query.isBlank()) {
            return Optional.empty();
        }

        String term = URLEncoder.encode(
                query.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT),
                StandardCharsets.UTF_8
        ).replace("+", "%20");

        return Optional.of(baseUrl + "/" + term + "?_q=" + term + "&map=ft");
    }
}
