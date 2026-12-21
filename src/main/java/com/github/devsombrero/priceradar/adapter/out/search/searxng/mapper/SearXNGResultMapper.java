package com.github.devsombrero.priceradar.adapter.out.search.searxng.mapper;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.extractor.PriceExtractor;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.model.Offer;
import com.github.devsombrero.priceradar.domain.model.Product;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
public class SearXNGResultMapper {

    private final PriceExtractor priceExtractor;
    private final String currency;

    public SearXNGResultMapper(
            PriceExtractor priceExtractor,
            @Value("${priceradar.search.searxng.currency:BRL}") String currency
    ) {
        this.priceExtractor = priceExtractor;
        this.currency = currency;
    }

    public Optional<String> extractUrl(Map<?, ?> result) {

        String url = getString(result, "url");

        return isValidUrl(url) ? Optional.of(url) : Optional.empty();
    }

    public Optional<ProductSearchResult> toProductSearchResult(
            Map<?, ?> result
    ) {
        return toProductSearchResult(result, null);
    }

    /**
     * Maps a SearXNG result, preferring data scraped from the product page.
     * Without page data, falls back to the price found in the search snippet.
     *
     * @param scrapedProduct data scraped from the product page, or null
     */
    public Optional<ProductSearchResult> toProductSearchResult(
            Map<?, ?> result,
            ScrapedProduct scrapedProduct
    ) {
        return toProductSearchResult(result, scrapedProduct, null);
    }

    /**
     * Maps a result of a known store: the store display name replaces the host
     * and the store's noise (" | KaBuM!", "Amazon.com.br: ") is removed from the title.
     *
     * @param store the store that owns the URL, or null
     */
    public Optional<ProductSearchResult> toProductSearchResult(
            Map<?, ?> result,
            ScrapedProduct scrapedProduct,
            EcommerceStore store
    ) {

        String title = getString(result, "title");
        String url = getString(result, "url");
        String description = getString(result, "content");
        String imageUrl = getString(result, "img_src");

        if (title == null || !isValidUrl(url)) {
            return Optional.empty();
        }

        String storeName = store != null
                ? store.displayName()
                : extractStoreName(url);

        if (storeName == null) {
            return Optional.empty();
        }

        boolean hasScrapedPrice =
                scrapedProduct != null && scrapedProduct.hasValidPrice();

        BigDecimal price;
        String offerCurrency;

        if (hasScrapedPrice) {
            price = scrapedProduct.price();
            offerCurrency = scrapedProduct.currency() != null
                    ? scrapedProduct.currency()
                    : currency;
        } else {
            Optional<BigDecimal> extractedPrice =
                    priceExtractor.extract(title, description);

            if (extractedPrice.isEmpty()
                    || extractedPrice.get().signum() <= 0) {
                return Optional.empty();
            }

            price = extractedPrice.get();
            offerCurrency = currency;
        }

        if (store != null) {
            title = store.cleanTitle(title);
        }

        if (scrapedProduct != null) {
            title = firstNonNull(scrapedProduct.name(), title);
            description = firstNonNull(scrapedProduct.description(), description);
            imageUrl = firstNonNull(scrapedProduct.imageUrl(), imageUrl);
        }

        return Optional.of(createProductSearchResult(
                title,
                description,
                imageUrl,
                url,
                storeName,
                price,
                offerCurrency
        ));
    }

    private ProductSearchResult createProductSearchResult(
            String title,
            String description,
            String imageUrl,
            String url,
            String storeName,
            BigDecimal price,
            String offerCurrency
    ) {

        UUID productId = UUID.randomUUID();

        Product product = new Product(
                productId,
                title,
                description,
                imageUrl
        );

        Offer offer = new Offer(
                UUID.randomUUID(),
                productId,
                storeName,
                url,
                price,
                offerCurrency
        );

        offer.setLastCheckedAt(LocalDateTime.now());

        return new ProductSearchResult(product, offer);
    }

    private String firstNonNull(String preferred, String fallback) {
        return preferred != null ? preferred : fallback;
    }

    private String getString(Map<?, ?> result, String field) {

        Object value = result.get(field);

        if (!(value instanceof String text) || text.isBlank()) {
            return null;
        }

        return text.strip();
    }

    private String extractStoreName(String url) {

        try {
            String host = URI.create(url).getHost();

            if (host == null) {
                return null;
            }

            return host.toLowerCase(Locale.ROOT)
                    .replaceFirst("^www\\.", "");

        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private boolean isValidUrl(String value) {

        if (value == null || value.isBlank()) {
            return false;
        }

        try {
            URI uri = URI.create(value);

            return uri.getHost() != null
                    && ("https".equalsIgnoreCase(uri.getScheme())
                    || "http".equalsIgnoreCase(uri.getScheme()));

        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}