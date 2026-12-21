package com.github.devsombrero.priceradar.adapter.out.scraping.parser.source;

import com.github.devsombrero.priceradar.adapter.out.scraping.model.PriceQuote;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.PriceNormalizer;
import com.github.devsombrero.priceradar.adapter.out.scraping.support.JsonValues;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.absoluteUrl;
import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.normalizeCurrency;
import static com.github.devsombrero.priceradar.adapter.out.scraping.support.JsonValues.decodedText;

/**
 * Reads schema.org Product objects from JSON-LD scripts, including
 * products nested in @graph or arrays, AggregateOffer.lowPrice and
 * priceSpecification. The first product with a price wins.
 */
public class JsonLdSource implements PageDataSource {

    private static final int MAX_JSON_DEPTH = 10;

    private final PriceNormalizer priceNormalizer;

    public JsonLdSource(PriceNormalizer priceNormalizer) {
        this.priceNormalizer = priceNormalizer;
    }

    @Override
    public ScrapedProduct read(Document document) {

        for (Element script : document.select("script[type=application/ld+json]")) {

            Optional<JsonNode> root = JsonValues.parse(script.data());

            if (root.isEmpty()) {
                continue;
            }

            List<JsonNode> products =
                    JsonValues.findObjects(root.get(), node -> isProductType(node.get("@type")), MAX_JSON_DEPTH);

            for (JsonNode product : products) {
                ScrapedProduct scraped = toScrapedProduct(product, document);

                if (scraped.hasValidPrice()) {
                    return scraped;
                }
            }

            if (!products.isEmpty()) {
                return toScrapedProduct(products.getFirst(), document);
            }
        }

        return ScrapedProduct.EMPTY;
    }

    private boolean isProductType(JsonNode type) {

        if (type == null) {
            return false;
        }

        if (type.isArray()) {
            for (JsonNode item : type) {
                if (isProductType(item)) {
                    return true;
                }
            }
            return false;
        }

        return type.isString() && "Product".equalsIgnoreCase(
                type.asString().replaceFirst("^.*[/:]", "")
        );
    }

    private ScrapedProduct toScrapedProduct(JsonNode product, Document document) {

        PriceQuote offer = findOffer(product.get("offers"), 0);

        return new ScrapedProduct(
                decodedText(product.get("name")),
                decodedText(product.get("description")),
                absoluteUrl(document, imageUrl(product.get("image"))),
                offer.amount(),
                offer.currency()
        );
    }

    private PriceQuote findOffer(JsonNode offers, int depth) {

        if (offers == null || depth > MAX_JSON_DEPTH) {
            return PriceQuote.EMPTY;
        }

        if (offers.isArray()) {
            for (JsonNode offer : offers) {
                PriceQuote found = findOffer(offer, depth + 1);

                if (found.hasAmount()) {
                    return found;
                }
            }
            return PriceQuote.EMPTY;
        }

        if (!offers.isObject()) {
            return PriceQuote.EMPTY;
        }

        JsonNode specification = offers.get("priceSpecification");
        if (specification != null && specification.isArray() && !specification.isEmpty()) {
            specification = specification.get(0);
        }

        BigDecimal price = firstPrice(
                offers.get("price"),
                offers.get("lowPrice"),
                specification == null ? null : specification.get("price")
        );

        if (price == null && offers.has("offers")) {
            return findOffer(offers.get("offers"), depth + 1);
        }

        String currency = decodedText(offers.get("priceCurrency"));

        if (currency == null && specification != null) {
            currency = decodedText(specification.get("priceCurrency"));
        }

        return new PriceQuote(price, normalizeCurrency(currency));
    }

    private BigDecimal firstPrice(JsonNode... candidates) {

        for (JsonNode candidate : candidates) {

            if (candidate == null || candidate.isNull()) {
                continue;
            }

            Optional<BigDecimal> price = candidate.isNumber()
                    ? JsonValues.positiveNumber(candidate)
                    : priceNormalizer.normalize(decodedText(candidate));

            if (price.isPresent()) {
                return price.get();
            }
        }

        return null;
    }

    private String imageUrl(JsonNode image) {

        if (image == null) {
            return null;
        }

        if (image.isArray()) {
            return image.isEmpty() ? null : imageUrl(image.get(0));
        }

        if (image.isObject()) {
            String url = decodedText(image.get("url"));
            return url != null ? url : decodedText(image.get("contentUrl"));
        }

        return decodedText(image);
    }
}
