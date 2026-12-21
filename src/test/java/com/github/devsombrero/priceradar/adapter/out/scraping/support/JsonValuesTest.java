package com.github.devsombrero.priceradar.adapter.out.scraping.support;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JsonValuesTest {

    @Test
    void shouldParseValidJsonOnly() {
        assertThat(JsonValues.parse("{\"a\":1}")).isPresent();
        assertThat(JsonValues.parse("{invalido")).isEmpty();
    }

    @Test
    void shouldReadScalarTextOnly() {
        JsonNode node = json("{\"name\":\" TV \",\"blank\":\" \",\"obj\":{},\"num\":10}");

        assertThat(JsonValues.text(node.get("name"))).isEqualTo("TV");
        assertThat(JsonValues.text(node.get("num"))).isEqualTo("10");
        assertThat(JsonValues.text(node.get("blank"))).isNull();
        assertThat(JsonValues.text(node.get("obj"))).isNull();
        assertThat(JsonValues.text(node.get("missing"))).isNull();
    }

    @Test
    void shouldDecodeHtmlEntitiesOnlyInDecodedText() {
        JsonNode node = json("{\"name\":\"TV 24&rdquo;\"}");

        assertThat(JsonValues.decodedText(node.get("name"))).isEqualTo("TV 24”");
        assertThat(JsonValues.text(node.get("name"))).isEqualTo("TV 24&rdquo;");
    }

    @Test
    void shouldAcceptOnlyPositiveNumbers() {
        JsonNode node = json("{\"a\":10.5,\"b\":0,\"c\":\"10\"}");

        assertThat(JsonValues.positiveNumber(node.get("a"))).contains(new BigDecimal("10.5"));
        assertThat(JsonValues.positiveNumber(node.get("b"))).isEmpty();
        assertThat(JsonValues.positiveNumber(node.get("c"))).isEmpty();
        assertThat(JsonValues.positiveNumber(null)).isEmpty();
    }

    @Test
    void shouldFindMatchingObjectsWithoutDescendingIntoThem() {
        JsonNode root = json("""
                {"a": [{"type": "x", "child": {"type": "x"}}], "b": {"c": {"type": "x"}}}
                """);

        List<JsonNode> found = JsonValues.findObjects(root, node -> node.has("type"), 10);

        assertThat(found).hasSize(2);
    }

    @Test
    void shouldStopAtMaxDepth() {
        JsonNode root = json("{\"a\":{\"b\":{\"c\":{\"type\":\"x\"}}}}");

        assertThat(JsonValues.findObjects(root, node -> node.has("type"), 2)).isEmpty();
        assertThat(JsonValues.findObjects(root, node -> node.has("type"), 3)).hasSize(1);
    }

    private static JsonNode json(String value) {
        return JsonValues.parse(value).orElseThrow();
    }
}
