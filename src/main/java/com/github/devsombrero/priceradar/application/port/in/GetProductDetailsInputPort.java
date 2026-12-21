package com.github.devsombrero.priceradar.application.port.in;

import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;

import java.util.UUID;

public interface GetProductDetailsInputPort {
    ProductSearchResult execute(UUID productId);
}
