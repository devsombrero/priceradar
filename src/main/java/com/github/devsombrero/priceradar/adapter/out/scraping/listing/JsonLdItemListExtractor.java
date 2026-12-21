package com.github.devsombrero.priceradar.adapter.out.scraping.listing;

import com.github.devsombrero.priceradar.adapter.out.scraping.model.ListedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.PriceNormalizer;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.source.JsonLdProductReader;
import com.github.devsombrero.priceradar.adapter.out.scraping.support.JsonValues;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads listing pages that describe their products as schema.org JSON-LD
 * (an ItemList of Product, as VTEX stores render their search pages).
 * Products without URL, name or price, or out of stock, are skipped.
 */
@Component
public class JsonLdItemListExtractor implements ListingExtractor {

    private static final String DEFAULT_CURRENCY = "BRL";

    private final JsonLdProductReader productReader;

    public JsonLdItemListExtractor(PriceNormalizer priceNormalizer) {
        this.productReader = new JsonLdProductReader(priceNormalizer);
    }

    @Override
    public List<ListedProduct> extract(Document document) {

        Map<String, ListedProduct> products = new LinkedHashMap<>();

        for (Element script : document.select("script[type=application/ld+json]")) {
            JsonValues.parse(script.data())
                    .map(root -> JsonValues.findObjects(
                            root, productReader::isProduct, JsonLdProductReader.MAX_JSON_DEPTH))
                    .orElse(List.of())
                    .forEach(node -> toListedProduct(node, document)
                            .forEach(product -> products.putIfAbsent(product.url(), product)));
        }

        return List.copyOf(products.values());
    }

    private List<ListedProduct> toListedProduct(JsonNode node, Document document) {

        if (productReader.isOutOfStock(node)) {
            return List.of();
        }

        ScrapedProduct scraped = productReader.read(node, document);

        return productReader.productUrl(node, document)
                .map(url -> new ListedProduct(
                        url,
                        scraped.name(),
                        scraped.description(),
                        scraped.imageUrl(),
                        scraped.price(),
                        scraped.currency() != null ? scraped.currency() : DEFAULT_CURRENCY))
                .filter(ListedProduct::isValid)
                .stream()
                .toList();
    }
}
