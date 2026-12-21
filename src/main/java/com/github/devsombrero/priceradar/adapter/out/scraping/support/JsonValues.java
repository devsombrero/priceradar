package com.github.devsombrero.priceradar.adapter.out.scraping.support;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jsoup.parser.Parser;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Null-safe helpers for JSON embedded in pages (JSON-LD, __NEXT_DATA__).
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class JsonValues {

    private static final JsonMapper JSON_MAPPER = JsonMapper.shared();

    public static Optional<JsonNode> parse(String json) {
        try {
            return Optional.ofNullable(JSON_MAPPER.readTree(json));
        } catch (JacksonException exception) {
            return Optional.empty();
        }
    }

    /**
     * Trimmed scalar value, or null for null, blank, objects and arrays.
     */
    public static String text(JsonNode node) {

        if (node == null || node.isNull() || node.isContainer()) {
            return null;
        }

        return HtmlValues.clean(node.asString());
    }

    /**
     * Like {@link #text(JsonNode)}, decoding HTML entities first:
     * JSON-LD strings often carry them ("24&amp;rdquo;").
     */
    public static String decodedText(JsonNode node) {

        if (node == null || node.isNull() || node.isContainer()) {
            return null;
        }

        String value = node.asString();

        return HtmlValues.clean(value.indexOf('&') >= 0
                ? Parser.unescapeEntities(value, false)
                : value);
    }

    /**
     * The number when it is a JSON number greater than zero.
     */
    public static Optional<BigDecimal> positiveNumber(JsonNode node) {

        if (node == null || !node.isNumber()) {
            return Optional.empty();
        }

        return Optional.of(node.decimalValue()).filter(value -> value.signum() > 0);
    }

    /**
     * Depth-first search for objects matching the predicate. A matching
     * object is collected and not searched further.
     */
    public static List<JsonNode> findObjects(JsonNode root, Predicate<JsonNode> matches, int maxDepth) {
        List<JsonNode> found = new ArrayList<>();
        collect(root, matches, maxDepth, 0, found);
        return found;
    }

    private static void collect(
            JsonNode node,
            Predicate<JsonNode> matches,
            int maxDepth,
            int depth,
            List<JsonNode> found
    ) {

        if (node == null || depth > maxDepth) {
            return;
        }

        if (node.isArray()) {
            for (JsonNode child : node) {
                collect(child, matches, maxDepth, depth + 1, found);
            }
            return;
        }

        if (!node.isObject()) {
            return;
        }

        if (matches.test(node)) {
            found.add(node);
            return;
        }

        for (JsonNode child : node.values()) {
            collect(child, matches, maxDepth, depth + 1, found);
        }
    }
}
