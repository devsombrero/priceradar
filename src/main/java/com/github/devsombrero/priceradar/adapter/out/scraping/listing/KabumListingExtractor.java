package com.github.devsombrero.priceradar.adapter.out.scraping.listing;

import com.github.devsombrero.priceradar.adapter.out.scraping.model.ListedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.support.JsonValues;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * KaBuM! listing pages are Next.js pages: the product list is embedded in
 * the __NEXT_DATA__ script (props.pageProps.data.catalogServer.data).
 * Each product has code, friendlyName, name, price, priceWithDiscount
 * (cash price) and, during flash sales, an "offer" with its own prices.
 */
@Component
public class KabumListingExtractor implements StoreListingExtractor {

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

        Map<String, ListedProduct> products = new LinkedHashMap<>();

        JsonValues.parse(script.data())
                .map(root -> JsonValues.findObjects(root, this::isProduct, MAX_DEPTH))
                .orElse(List.of())
                .stream()
                .map(this::toListedProduct)
                .filter(product -> product != null && product.isValid())
                .forEach(product -> products.putIfAbsent(product.url(), product));

        return List.copyOf(products.values());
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
        String slug = JsonValues.text(node.get("friendlyName"));

        if (code == null || code.isBlank() || slug == null) {
            return null;
        }

        String description = JsonValues.text(node.get("description"));

        return new ListedProduct(
                PRODUCT_URL.formatted(code.strip(), slug),
                JsonValues.text(node.get("name")),
                description != null ? description : JsonValues.text(node.get("tagDescription")),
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
            Optional<BigDecimal> value = JsonValues.positiveNumber(candidate);

            if (value.isPresent()) {
                return value.get();
            }
        }

        return null;
    }

    private String image(JsonNode node) {

        String image = JsonValues.text(node.get("image"));

        if (image == null) {
            image = JsonValues.text(node.get("thumbnail"));
        }

        if (image == null && node.has("images") && node.get("images").isArray()
                && !node.get("images").isEmpty()) {
            image = JsonValues.text(node.get("images").get(0));
        }

        return image != null && image.startsWith("https://") ? image : null;
    }
}
