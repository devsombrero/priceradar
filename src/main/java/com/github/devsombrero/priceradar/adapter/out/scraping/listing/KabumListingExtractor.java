package com.github.devsombrero.priceradar.adapter.out.scraping.listing;

import com.github.devsombrero.priceradar.adapter.out.scraping.model.ListedProduct;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * KaBuM! listing pages are Next.js pages: the product list is embedded in
 * the __NEXT_DATA__ script (props.pageProps.data.catalogServer.data).
 * Each product has code, friendlyName, name, price, priceWithDiscount
 * (cash price) and, during flash sales, an "offer" with its own prices.
 */
@Component
public class KabumListingExtractor implements ListingExtractor {

    private static final JsonMapper JSON_MAPPER = JsonMapper.shared();
    private static final String PRODUCT_URL = "https://www.kabum.com.br/produto/%s/%s";
    private static final int MAX_DEPTH = 12;

    private final Clock clock;

    public KabumListingExtractor() {
        this(Clock.systemUTC());
    }

    public KabumListingExtractor(Clock clock) {
        this.clock = clock;
    }

    @Override
    public String storeId() {
        return "kabum";
    }

    @Override
    public List<ListedProduct> extract(Document document) {

        Element script = document.selectFirst("script#__NEXT_DATA__");

        if (script == null) {
            return List.of();
        }

        JsonNode root;

        try {
            root = JSON_MAPPER.readTree(script.data());
        } catch (JacksonException exception) {
            return List.of();
        }

        Map<String, ListedProduct> products = new LinkedHashMap<>();
        collect(root, products, 0);

        return List.copyOf(products.values());
    }

    private void collect(JsonNode node, Map<String, ListedProduct> products, int depth) {

        if (node == null || depth > MAX_DEPTH) {
            return;
        }

        if (node.isArray()) {
            for (JsonNode child : node) {
                collect(child, products, depth + 1);
            }
            return;
        }

        if (!node.isObject()) {
            return;
        }

        if (isProduct(node)) {
            ListedProduct product = toListedProduct(node);

            if (product != null && product.isValid()) {
                products.putIfAbsent(product.url(), product);
            }
            return;
        }

        for (JsonNode child : node.values()) {
            collect(child, products, depth + 1);
        }
    }

    private boolean isProduct(JsonNode node) {
        return node.hasNonNull("code")
                && node.hasNonNull("friendlyName")
                && node.hasNonNull("name");
    }

    private ListedProduct toListedProduct(JsonNode node) {

        if (node.has("available") && !node.get("available").asBoolean(true)) {
            return null;
        }

        String code = node.get("code").asString();
        String slug = text(node.get("friendlyName"));

        if (code == null || code.isBlank() || slug == null) {
            return null;
        }

        String description = text(node.get("description"));

        return new ListedProduct(
                PRODUCT_URL.formatted(code.strip(), slug),
                text(node.get("name")),
                description != null ? description : text(node.get("tagDescription")),
                image(node),
                price(node),
                "BRL"
        );
    }

    /**
     * Cash price shown on the card: the flash-sale price while the sale is
     * running, otherwise priceWithDiscount, otherwise the list price.
     */
    private BigDecimal price(JsonNode node) {

        JsonNode offer = node.get("offer");

        if (offer != null && offer.isObject() && isActive(offer)) {
            BigDecimal offerPrice = firstPositive(offer.get("priceWithDiscount"), offer.get("price"));

            if (offerPrice != null) {
                return offerPrice;
            }
        }

        return firstPositive(node.get("priceWithDiscount"), node.get("price"));
    }

    private boolean isActive(JsonNode offer) {

        long now = clock.instant().getEpochSecond();
        long startsAt = offer.path("startsAt").asLong(0);
        long endsAt = offer.path("endsAt").asLong(Long.MAX_VALUE);

        return now >= startsAt && now < endsAt;
    }

    private BigDecimal firstPositive(JsonNode... candidates) {

        for (JsonNode candidate : candidates) {
            if (candidate != null && candidate.isNumber()) {
                BigDecimal value = candidate.decimalValue();

                if (value.signum() > 0) {
                    return value;
                }
            }
        }

        return null;
    }

    private String image(JsonNode node) {

        String image = text(node.get("image"));

        if (image == null) {
            image = text(node.get("thumbnail"));
        }

        if (image == null && node.has("images") && node.get("images").isArray()
                && !node.get("images").isEmpty()) {
            image = text(node.get("images").get(0));
        }

        return image != null && image.startsWith("https://") ? image : null;
    }

    private String text(JsonNode node) {

        if (node == null || node.isNull() || node.isContainer()) {
            return null;
        }

        String value = node.asString().strip();

        return value.isEmpty() ? null : value;
    }
}
