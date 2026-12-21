package com.github.devsombrero.priceradar.adapter.out.scraping.parser.source;

import com.github.devsombrero.priceradar.adapter.out.scraping.model.PriceQuote;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.PriceNormalizer;
import com.github.devsombrero.priceradar.adapter.out.scraping.support.JsonValues;
import lombok.RequiredArgsConstructor;
import org.jsoup.nodes.Document;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.absoluteUrl;
import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.normalizeCurrency;
import static com.github.devsombrero.priceradar.adapter.out.scraping.support.JsonValues.decodedText;

/**
 * Reads one schema.org Product object: name, description, image, price
 * (Offer, AggregateOffer.lowPrice or priceSpecification), URL and stock.
 * Shared by product pages and listing pages.
 */
@RequiredArgsConstructor
public class JsonLdProductReader {

    public static final int MAX_JSON_DEPTH = 10;

    private final PriceNormalizer priceNormalizer;

    /**
     * True for nodes whose @type is Product, also as a full schema.org URL
     * or inside a type array.
     */
    public boolean isProduct(JsonNode node) {
        return node != null && isProductType(node.get("@type"));
    }

    public ScrapedProduct read(JsonNode product, Document document) {

        PriceQuote offer = findOffer(product.get("offers"), 0);

        return new ScrapedProduct(
                decodedText(product.get("name")),
                decodedText(product.get("description")),
                absoluteUrl(document, imageUrl(product.get("image"))),
                offer.amount(),
                offer.currency()
        );
    }

    /**
     * The product page URL from "url" or "@id", resolved against the page.
     */
    public Optional<String> productUrl(JsonNode product, Document document) {

        String url = decodedText(product.get("url"));

        if (url == null) {
            url = decodedText(product.get("@id"));
        }

        return Optional.ofNullable(absoluteUrl(document, url));
    }

    /**
     * True when every offer that states availability is out of stock.
     * Offers without availability count as available.
     */
    public boolean isOutOfStock(JsonNode product) {

        List<String> availabilities = new ArrayList<>();
        collectAvailability(product.get("offers"), availabilities, 0);

        return !availabilities.isEmpty()
                && availabilities.stream().allMatch(value -> value.contains("OutOfStock")
                || value.contains("SoldOut")
                || value.contains("Discontinued"));
    }

    private void collectAvailability(JsonNode offers, List<String> availabilities, int depth) {

        if (offers == null || depth > MAX_JSON_DEPTH) {
            return;
        }

        if (offers.isArray()) {
            offers.forEach(offer -> collectAvailability(offer, availabilities, depth + 1));
            return;
        }

        String availability = JsonValues.text(offers.get("availability"));

        if (availability != null) {
            availabilities.add(availability);
        }

        collectAvailability(offers.get("offers"), availabilities, depth + 1);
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
