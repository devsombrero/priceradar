package com.github.devsombrero.priceradar.adapter.out.scraping.parser;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.source.JsonLdSource;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.source.MetaTagSource;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.source.MicrodataSource;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.source.PageDataSource;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.source.StoreSelectorSource;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Reads product data from an e-commerce page.
 * Sources, in priority order:
 * 1. Store-specific CSS selectors, when the store is known
 * 2. JSON-LD schema.org Product
 * 3. OpenGraph / product meta tags
 * 4. schema.org microdata (itemprop)
 */
@Component
public class ProductPageParser {

    private final StoreSelectorSource storeSelectorSource;
    private final List<PageDataSource> genericSources;

    public ProductPageParser(PriceNormalizer priceNormalizer) {
        this.storeSelectorSource = new StoreSelectorSource(priceNormalizer);
        this.genericSources = List.of(
                new JsonLdSource(priceNormalizer),
                new MetaTagSource(priceNormalizer),
                new MicrodataSource(priceNormalizer)
        );
    }

    public Optional<ScrapedProduct> parse(Document document) {
        return parse(document, StoreSelectors.NONE);
    }

    public Optional<ScrapedProduct> parse(Document document, StoreSelectors selectors) {

        List<ScrapedProduct> found = new ArrayList<>();
        found.add(storeSelectorSource.read(document, selectors));
        genericSources.forEach(source -> found.add(source.read(document)));

        ScrapedProduct merged = ScrapedProductMerger.merge(found);

        return merged.isEmpty() ? Optional.empty() : Optional.of(merged);
    }
}
