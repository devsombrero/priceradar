package com.github.devsombrero.priceradar.adapter.out.search.mapper;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ListedProduct;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.model.Offer;
import com.github.devsombrero.priceradar.domain.model.Product;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Component
public class ListedProductMapper {

    private static final String DEFAULT_CURRENCY = "BRL";

    public Optional<ProductSearchResult> toProductSearchResult(
            ListedProduct listedProduct,
            EcommerceStore store
    ) {

        if (listedProduct == null || !listedProduct.isValid() || store == null) {
            return Optional.empty();
        }

        UUID productId = UUID.randomUUID();

        Product product = new Product(
                productId,
                store.cleanTitle(listedProduct.name()),
                listedProduct.description(),
                listedProduct.imageUrl()
        );

        Offer offer = new Offer(
                UUID.randomUUID(),
                productId,
                store.displayName(),
                listedProduct.url(),
                listedProduct.price(),
                listedProduct.currency() != null ? listedProduct.currency() : DEFAULT_CURRENCY
        );

        offer.setLastCheckedAt(LocalDateTime.now());

        return Optional.of(new ProductSearchResult(product, offer));
    }
}
