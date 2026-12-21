package com.github.devsombrero.priceradar.adapter.out.search.searxng.mapper;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.PriceQuote;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.search.factory.ProductSearchResultFactory;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.extractor.PriceExtractor;
import com.github.devsombrero.priceradar.adapter.out.support.WebUrls;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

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
                : WebUrls.hostWithoutWww(url).orElse(null);

        if (storeName == null) {
            return Optional.empty();
        }

        Optional<PriceQuote> offerPrice = resolvePrice(title, description, scrapedProduct);

        if (offerPrice.isEmpty()) {
            return Optional.empty();
        }

        if (store != null) {
            title = store.cleanTitle(title);
        }

        if (scrapedProduct != null) {
            title = firstNonNull(scrapedProduct.name(), title);
            description = firstNonNull(scrapedProduct.description(), description);
            imageUrl = firstNonNull(scrapedProduct.imageUrl(), imageUrl);
        }

        return Optional.of(ProductSearchResultFactory.create(
                title,
                description,
                imageUrl,
                storeName,
                url,
                offerPrice.get().amount(),
                offerPrice.get().currency()
        ));
    }

    /**
     * The scraped page price when valid (with its currency, else the configured
     * one); otherwise the price written in the search snippet.
     */
    private Optional<PriceQuote> resolvePrice(
            String title,
            String description,
            ScrapedProduct scrapedProduct
    ) {

        if (scrapedProduct != null && scrapedProduct.hasValidPrice()) {
            return Optional.of(new PriceQuote(
                    scrapedProduct.price(),
                    firstNonNull(scrapedProduct.currency(), currency)
            ));
        }

        return priceExtractor.extract(title, description)
                .filter(price -> price.signum() > 0)
                .map(price -> new PriceQuote(price, currency));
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

    private boolean isValidUrl(String value) {
        return WebUrls.isHttpUrl(value);
    }
}
