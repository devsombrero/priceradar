package com.github.devsombrero.priceradar.adapter.out.scraping.parser.source;

import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.PriceNormalizer;
import com.github.devsombrero.priceradar.adapter.out.scraping.support.JsonValues;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Optional;

/**
 * Reads schema.org Product objects from JSON-LD scripts, including
 * products nested in @graph or arrays, AggregateOffer.lowPrice and
 * priceSpecification. The first product with a price wins.
 */
public class JsonLdSource implements PageDataSource {

    private final JsonLdProductReader productReader;

    public JsonLdSource(PriceNormalizer priceNormalizer) {
        this.productReader = new JsonLdProductReader(priceNormalizer);
    }

    @Override
    public ScrapedProduct read(Document document) {

        for (Element script : document.select("script[type=application/ld+json]")) {

            Optional<JsonNode> root = JsonValues.parse(script.data());

            if (root.isEmpty()) {
                continue;
            }

            List<JsonNode> products = JsonValues.findObjects(
                    root.get(), productReader::isProduct, JsonLdProductReader.MAX_JSON_DEPTH);

            for (JsonNode product : products) {
                ScrapedProduct scraped = productReader.read(product, document);

                if (scraped.hasValidPrice()) {
                    return scraped;
                }
            }

            if (!products.isEmpty()) {
                return productReader.read(products.getFirst(), document);
            }
        }

        return ScrapedProduct.EMPTY;
    }
}
