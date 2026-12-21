package com.github.devsombrero.priceradar.application.port.out;

import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;

import java.util.List;

public interface SearchProviderOutputPort {
    List<ProductSearchResult> search(String query);
}
