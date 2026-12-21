package com.github.devsombrero.priceradar.application.usecase;

import com.github.devsombrero.priceradar.application.port.in.GetProductDetailsInputPort;
import com.github.devsombrero.priceradar.application.port.out.SearchResultCacheOutputPort;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.exception.EntityNotFoundException;

import java.util.UUID;

public class GetProductDetailsUseCase implements GetProductDetailsInputPort {

    private final SearchResultCacheOutputPort searchResultCacheOutputPort;

    public GetProductDetailsUseCase(
            final SearchResultCacheOutputPort searchResultCacheOutputPort
    ) {
        this.searchResultCacheOutputPort = searchResultCacheOutputPort;
    }

    @Override
    public ProductSearchResult execute(UUID productId) {

        if (productId == null) {
            throw new EntityNotFoundException("Product id cannot be null");
        }

        return searchResultCacheOutputPort.findByProductId(productId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Product " + productId + " not found or expired"
                ));
    }
}
