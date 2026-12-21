package com.github.devsombrero.priceradar.mock;

import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.model.Offer;
import com.github.devsombrero.priceradar.domain.model.Product;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

public final class ProductMockData {

    public static final String DEFAULT_STORE_NAME = "Store A";
    public static final String DEFAULT_PRODUCT_URL = "https://a.com/1";
    public static final String DEFAULT_PRODUCT_NAME = "Smart TV 55";
    public static final String DEFAULT_DESCRIPTION = "4K TV";
    public static final String DEFAULT_IMAGE_URL = "https://img.com/tv.png";
    public static final BigDecimal DEFAULT_PRICE = new BigDecimal("2999.90");
    public static final String DEFAULT_CURRENCY = "BRL";

    private ProductMockData() {
    }

    public static Product product(UUID id) {
        return new Product(
                id,
                DEFAULT_PRODUCT_NAME,
                DEFAULT_DESCRIPTION,
                DEFAULT_IMAGE_URL
        );
    }

    public static Offer offer(UUID productId, String storeName, String productUrl) {
        return new Offer(
                UUID.randomUUID(),
                productId,
                storeName,
                productUrl,
                DEFAULT_PRICE,
                DEFAULT_CURRENCY
        );
    }

    public static ProductSearchResult searchResult() {
        return searchResult(DEFAULT_STORE_NAME, DEFAULT_PRODUCT_URL);
    }

    public static ProductSearchResult searchResult(String storeName, String productUrl) {
        UUID productId = UUID.randomUUID();
        return new ProductSearchResult(
                product(productId),
                offer(productId, storeName, productUrl)
        );
    }

    public static List<ProductSearchResult> searchResults(
            String storeName,
            String baseUrl,
            int startInclusive,
            int endExclusive
    ) {
        return IntStream.range(startInclusive, endExclusive)
                .mapToObj(i -> searchResult(storeName, baseUrl + i))
                .toList();
    }
}
