package com.github.devsombrero.priceradar.adapter.out.search.searxng;

import com.github.devsombrero.priceradar.adapter.out.search.searxng.client.SearXNGClient;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.mapper.SearXNGResultMapper;
import com.github.devsombrero.priceradar.application.port.out.SearchProviderOutputPort;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class SearXNGSearchAdapter implements SearchProviderOutputPort {

    private final SearXNGClient searXNGClient;
    private final SearXNGResultMapper resultMapper;
    private final int maxResults;

    public SearXNGSearchAdapter(
            SearXNGClient searXNGClient,
            SearXNGResultMapper resultMapper,
            @Value("${priceradar.search.searxng.max-results:20}") int maxResults
    ) {
        this.searXNGClient = searXNGClient;
        this.resultMapper = resultMapper;
        this.maxResults = maxResults;
    }

    @Override
    public List<ProductSearchResult> search(String query) {

        List<Map<?, ?>> results = searXNGClient.search(query);

        List<ProductSearchResult> products = new ArrayList<>();

        for (Map<?, ?> result : results) {

            resultMapper.toProductSearchResult(result)
                    .ifPresent(products::add);

            if (products.size() >= maxResults) {
                break;
            }
        }

        return List.copyOf(products);
    }
}