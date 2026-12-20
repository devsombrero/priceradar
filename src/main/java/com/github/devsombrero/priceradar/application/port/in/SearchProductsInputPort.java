package com.github.devsombrero.priceradar.application.port.in;

import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;

import java.util.List;

public interface SearchProductsInputPort {
    List<ProductSearchResult> execute(String query);
}
