package com.github.devsombrero.priceradar.adapter.out.search.searxng.mapper;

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

    public Optional<ProductSearchResult> toProductSearchResult(
            Map<?, ?> result
    ) {

        String title = getString(result, "title");
        String url = getString(result, "url");
        String description = getString(result, "content");
        String imageUrl = getString(result, "img_src");

        if (title == null || !isValidUrl(url)) {
            return Optional.empty();
        }

        Optional<BigDecimal> extractedPrice =
                priceExtractor.extract(title, description);

        if (extractedPrice.isEmpty()
                || extractedPrice.get().signum() <= 0) {
            return Optional.empty();
        }

        String storeName = extractStoreName(url);

        if (storeName == null) {
            return Optional.empty();
        }

        return Optional.of(createProductSearchResult(
                title,
                description,
                imageUrl,
                url,
                storeName,
                extractedPrice.get()
        ));
    }

    private ProductSearchResult createProductSearchResult(
            String title,
            String description,
            String imageUrl,
            String url,
            String storeName,
            BigDecimal price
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
                currency
        );

        offer.setLastCheckedAt(LocalDateTime.now());

        return new ProductSearchResult(product, offer);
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