package com.github.devsombrero.priceradar.adapter.out.scraping.support;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HtmlValuesTest {

    @Test
    void shouldCleanBlankValuesToNull() {
        assertThat(HtmlValues.clean("  texto ")).isEqualTo("texto");
        assertThat(HtmlValues.clean("   ")).isNull();
        assertThat(HtmlValues.clean(null)).isNull();
    }

    @Test
    void shouldReturnFirstNonNull() {
        assertThat(HtmlValues.firstNonNull(null, "b", "c")).isEqualTo("b");
        assertThat(HtmlValues.firstNonNull((String) null)).isNull();
    }

    @Test
    void shouldNormalizeCurrencyCodes() {
        assertThat(HtmlValues.normalizeCurrency(" brl ")).isEqualTo("BRL");
        assertThat(HtmlValues.normalizeCurrency("R$")).isNull();
        assertThat(HtmlValues.normalizeCurrency(null)).isNull();
    }

    @Test
    void shouldResolveRelativeUrlsAgainstPageLocation() {
        Document document = Jsoup.parse("<html></html>", "https://loja.com/produto/1");

        assertThat(HtmlValues.absoluteUrl(document, "/img/a.jpg")).isEqualTo("https://loja.com/img/a.jpg");
        assertThat(HtmlValues.absoluteUrl(document, "https://cdn.com/a.jpg")).isEqualTo("https://cdn.com/a.jpg");
        assertThat(HtmlValues.absoluteUrl(document, "javascript:alert(1)")).isNull();
        assertThat(HtmlValues.absoluteUrl(Jsoup.parse("<html></html>"), "/img/a.jpg")).isNull();
    }

    @Test
    void shouldIgnoreInvalidSelectors() {
        Document document = Jsoup.parse("<p class='x'>a</p>");

        assertThat(HtmlValues.selectFirst(document, "p[")).isNull();
        assertThat(HtmlValues.selectAll(document, "p[")).isEmpty();
        assertThat(HtmlValues.selectFirst(document, ".x").text()).isEqualTo("a");
    }
}
