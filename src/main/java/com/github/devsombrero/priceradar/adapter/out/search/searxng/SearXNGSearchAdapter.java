package com.github.devsombrero.priceradar.adapter.out.search.searxng;

import com.github.devsombrero.priceradar.adapter.out.scraping.ProductPageScraper;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.client.SearXNGClient;
import com.github.devsombrero.priceradar.adapter.out.search.searxng.mapper.SearXNGResultMapper;
import com.github.devsombrero.priceradar.application.port.out.SearchProviderOutputPort;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class SearXNGSearchAdapter implements SearchProviderOutputPort {

    private final SearXNGClient searXNGClient;
    private final SearXNGResultMapper resultMapper;
    private final ProductPageScraper productPageScraper;
    private final int maxResults;

    public SearXNGSearchAdapter(
            SearXNGClient searXNGClient,
            SearXNGResultMapper resultMapper,
            ProductPageScraper productPageScraper,
            @Value("${priceradar.search.searxng.max-results:20}") int maxResults
    ) {
        this.searXNGClient = searXNGClient;
        this.resultMapper = resultMapper;
        this.productPageScraper = productPageScraper;
        this.maxResults = maxResults;
    }

    @Override
    public List<ProductSearchResult> search(String query) {

        List<Map<?, ?>> results = searXNGClient.search(query);

        List<String> urlsToScrape = results.stream()
                .map(resultMapper::extractUrl)
                .flatMap(Optional::stream)
                .distinct()
                .limit(maxResults)
                .toList();

        Map<String, ScrapedProduct> scrapedPages =
                productPageScraper.scrapeAll(urlsToScrape);

        List<ProductSearchResult> products = new ArrayList<>();

        for (Map<?, ?> result : results) {

            ScrapedProduct scrapedProduct = resultMapper.extractUrl(result)
                    .map(scrapedPages::get)
                    .orElse(null);

            resultMapper.toProductSearchResult(result, scrapedProduct)
                    .ifPresent(products::add);

            if (products.size() >= maxResults) {
                break;
            }
        }

        return List.copyOf(products);
    }
}
