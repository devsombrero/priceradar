package com.github.devsombrero.priceradar.adapter.out.search.mapper;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ListedProduct;
import com.github.devsombrero.priceradar.adapter.out.search.factory.ProductSearchResultFactory;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import org.springframework.stereotype.Component;

import java.util.Optional;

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

        return Optional.of(ProductSearchResultFactory.create(
                store.cleanTitle(listedProduct.name()),
                listedProduct.description(),
                listedProduct.imageUrl(),
                store.displayName(),
                listedProduct.url(),
                listedProduct.price(),
                listedProduct.currency() != null ? listedProduct.currency() : DEFAULT_CURRENCY
        ));
    }
}
