package com.github.devsombrero.priceradar.adapter.out.scraping.parser;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Entities;
import org.jsoup.parser.Parser;
import org.jsoup.select.Elements;
import org.jsoup.select.Selector;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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

    private static final JsonMapper JSON_MAPPER = JsonMapper.shared();
    private static final int MAX_JSON_DEPTH = 10;

    private final PriceNormalizer priceNormalizer;

    public ProductPageParser(PriceNormalizer priceNormalizer) {
        this.priceNormalizer = priceNormalizer;
    }

    public Optional<ScrapedProduct> parse(Document document) {
        return parse(document, StoreSelectors.NONE);
    }

    public Optional<ScrapedProduct> parse(Document document, StoreSelectors selectors) {

        ScrapedProduct fromStore = parseStoreSelectors(document, selectors);
        ScrapedProduct fromJsonLd = parseJsonLd(document);
        ScrapedProduct fromMeta = parseMetaTags(document);
        ScrapedProduct fromMicrodata = parseMicrodata(document);

        ScrapedProduct merged = merge(fromStore, fromJsonLd, fromMeta, fromMicrodata);

        return merged.isEmpty() ? Optional.empty() : Optional.of(merged);
    }

    private ScrapedProduct parseStoreSelectors(Document document, StoreSelectors selectors) {

        if (selectors == null || selectors.isEmpty()) {
            return emptyProduct();
        }

        String price = firstSelected(document, selectors.price());

        return new ScrapedProduct(
                firstSelected(document, selectors.name()),
                firstDescription(document, selectors.description()),
                absoluteUrl(document, firstImage(document, selectors.image())),
                priceNormalizer.normalize(price).orElse(null),
                null
        );
    }

    private String firstSelected(Document document, List<String> selectors) {

        for (String selector : selectors) {
            Element element = selectFirst(document, selector);

            if (element == null) {
                continue;
            }

            String value = element.hasAttr("content")
                    ? clean(element.attr("content"))
                    : clean(element.text());

            if (value != null) {
                return value;
            }
        }

        return null;
    }

    private String firstImage(Document document, List<String> selectors) {

        for (String selector : selectors) {
            Element element = selectFirst(document, selector);

            if (element == null) {
                continue;
            }

            for (String attribute : List.of("data-old-hires", "data-zoom-image", "data-src", "src", "content", "href")) {
                String value = clean(element.attr(attribute));

                if (value != null && !value.startsWith("data:")) {
                    return value;
                }
            }
        }

        return null;
    }

    /**
     * A selector that matches many elements (e.g. "#feature-bullets li") becomes a list;
     * a single element keeps its HTML so the description formatter can keep its structure.
     */
    private String firstDescription(Document document, List<String> selectors) {

        for (String selector : selectors) {
            Elements elements = selectAll(document, selector);

            if (elements.isEmpty()) {
                continue;
            }

            if (elements.size() == 1) {
                String html = clean(elements.first().html());

                if (html != null) {
                    return html;
                }
                continue;
            }

            StringBuilder list = new StringBuilder("<ul>");

            for (Element element : elements) {
                String text = clean(element.text());

                if (text != null) {
                    list.append("<li>")
                            .append(Entities.escape(text))
                            .append("</li>");
                }
            }

            list.append("</ul>");

            if (list.length() > "<ul></ul>".length()) {
                return list.toString();
            }
        }

        return null;
    }

    private Element selectFirst(Document document, String selector) {
        try {
            return document.selectFirst(selector);
        } catch (Selector.SelectorParseException exception) {
            return null;
        }
    }

    private Elements selectAll(Document document, String selector) {
        try {
            return document.select(selector);
        } catch (Selector.SelectorParseException exception) {
            return new Elements();
        }
    }

    private ScrapedProduct parseJsonLd(Document document) {

        for (Element script : document.select("script[type=application/ld+json]")) {

            JsonNode root;

            try {
                root = JSON_MAPPER.readTree(script.data());
            } catch (JacksonException exception) {
                continue;
            }

            List<JsonNode> products = new ArrayList<>();
            collectProducts(root, products, 0);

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

        return emptyProduct();
    }

    private void collectProducts(JsonNode node, List<JsonNode> products, int depth) {

        if (node == null || depth > MAX_JSON_DEPTH) {
            return;
        }

        if (node.isArray()) {
            for (JsonNode child : node) {
                collectProducts(child, products, depth + 1);
            }
            return;
        }

        if (!node.isObject()) {
            return;
        }

        if (isProductType(node.get("@type"))) {
            products.add(node);
            return;
        }

        for (JsonNode child : node.values()) {
            collectProducts(child, products, depth + 1);
        }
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

        PriceAndCurrency offer = findOffer(product.get("offers"), 0);

        return new ScrapedProduct(
                text(product.get("name")),
                text(product.get("description")),
                absoluteUrl(document, imageUrl(product.get("image"))),
                offer.price(),
                offer.currency()
        );
    }

    private PriceAndCurrency findOffer(JsonNode offers, int depth) {

        if (offers == null || depth > MAX_JSON_DEPTH) {
            return PriceAndCurrency.EMPTY;
        }

        if (offers.isArray()) {
            for (JsonNode offer : offers) {
                PriceAndCurrency found = findOffer(offer, depth + 1);

                if (found.price() != null) {
                    return found;
                }
            }
            return PriceAndCurrency.EMPTY;
        }

        if (!offers.isObject()) {
            return PriceAndCurrency.EMPTY;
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

        String currency = text(offers.get("priceCurrency"));

        if (currency == null && specification != null) {
            currency = text(specification.get("priceCurrency"));
        }

        return new PriceAndCurrency(price, normalizeCurrency(currency));
    }

    private BigDecimal firstPrice(JsonNode... candidates) {

        for (JsonNode candidate : candidates) {

            if (candidate == null || candidate.isNull()) {
                continue;
            }

            Optional<BigDecimal> price = candidate.isNumber()
                    ? Optional.of(candidate.decimalValue()).filter(value -> value.signum() > 0)
                    : priceNormalizer.normalize(text(candidate));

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
            String url = text(image.get("url"));
            return url != null ? url : text(image.get("contentUrl"));
        }

        return text(image);
    }

    private ScrapedProduct parseMetaTags(Document document) {

        String price = firstNonBlank(
                meta(document, "product:price:amount"),
                meta(document, "og:price:amount")
        );

        String currency = firstNonBlank(
                meta(document, "product:price:currency"),
                meta(document, "og:price:currency")
        );

        return new ScrapedProduct(
                meta(document, "og:title"),
                firstNonBlank(
                        meta(document, "og:description"),
                        meta(document, "description")
                ),
                absoluteUrl(document, meta(document, "og:image")),
                priceNormalizer.normalize(price).orElse(null),
                normalizeCurrency(currency)
        );
    }

    private ScrapedProduct parseMicrodata(Document document) {

        Element scope = document.selectFirst("[itemtype~=(?i)schema.org/Product]");
        Element root = scope != null ? scope : document;

        return new ScrapedProduct(
                scope == null ? null : itemprop(scope, "name"),
                scope == null ? null : itemprop(scope, "description"),
                absoluteUrl(document, itemprop(root, "image")),
                priceNormalizer.normalize(itemprop(root, "price")).orElse(null),
                normalizeCurrency(itemprop(root, "priceCurrency"))
        );
    }

    private String itemprop(Element root, String property) {

        Element element = root.selectFirst("[itemprop=" + property + "]");

        if (element == null) {
            return null;
        }

        for (String attribute : List.of("content", "src", "href")) {
            if (element.hasAttr(attribute)) {
                return clean(element.attr(attribute));
            }
        }

        return clean(element.text());
    }

    private String meta(Document document, String key) {

        Element element = document.selectFirst(
                "meta[property=" + key + "], meta[name=" + key + "]"
        );

        return element == null ? null : clean(element.attr("content"));
    }

    private ScrapedProduct merge(ScrapedProduct... sources) {

        String name = null;
        String description = null;
        String imageUrl = null;
        BigDecimal price = null;
        String currency = null;

        for (ScrapedProduct source : sources) {
            name = name != null ? name : source.name();
            description = description != null ? description : source.description();
            imageUrl = imageUrl != null ? imageUrl : source.imageUrl();

            if (price == null && source.hasValidPrice()) {
                price = source.price();
                currency = source.currency();
            }
        }

        if (currency == null) {
            for (ScrapedProduct source : sources) {
                if (source.currency() != null) {
                    currency = source.currency();
                    break;
                }
            }
        }

        return new ScrapedProduct(name, description, imageUrl, price, currency);
    }

    private String absoluteUrl(Document document, String url) {

        if (url == null) {
            return null;
        }

        try {
            URI uri = URI.create(url);

            if (uri.isAbsolute()) {
                return isHttp(uri) ? url : null;
            }

            String location = document.location();

            if (location == null || location.isBlank()) {
                return null;
            }

            URI resolved = URI.create(location).resolve(uri);
            return isHttp(resolved) ? resolved.toString() : null;

        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private boolean isHttp(URI uri) {
        return "http".equalsIgnoreCase(uri.getScheme())
                || "https".equalsIgnoreCase(uri.getScheme());
    }

    private String normalizeCurrency(String currency) {

        if (currency == null) {
            return null;
        }

        String code = currency.strip().toUpperCase(Locale.ROOT);

        return code.matches("[A-Z]{3}") ? code : null;
    }

    private String text(JsonNode node) {

        if (node == null || node.isNull() || node.isContainer()) {
            return null;
        }

        String value = node.asString();

        // JSON-LD strings often carry HTML entities ("24&rdquo;")
        return clean(value.indexOf('&') >= 0
                ? Parser.unescapeEntities(value, false)
                : value);
    }

    private String firstNonBlank(String... values) {

        for (String value : values) {
            if (value != null) {
                return value;
            }
        }

        return null;
    }

    private String clean(String value) {

        if (value == null) {
            return null;
        }

        String stripped = value.strip();

        return stripped.isEmpty() ? null : stripped;
    }

    private ScrapedProduct emptyProduct() {
        return new ScrapedProduct(null, null, null, null, null);
    }

    private record PriceAndCurrency(BigDecimal price, String currency) {

        private static final PriceAndCurrency EMPTY = new PriceAndCurrency(null, null);
    }
}
