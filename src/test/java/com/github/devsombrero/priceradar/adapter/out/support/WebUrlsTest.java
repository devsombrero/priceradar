package com.github.devsombrero.priceradar.adapter.out.support;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

class WebUrlsTest {

    @Test
    void shouldParseStrippingWhitespace() {
        assertThat(WebUrls.parse("  https://loja.com/p  ")).contains(URI.create("https://loja.com/p"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "http://exa mple.com"})
    void shouldNotParseBlankOrMalformed(String url) {
        assertThat(WebUrls.parse(url)).isEmpty();
    }

    @Test
    void shouldAcceptOnlyHttpUrlsWithHost() {
        assertThat(WebUrls.isHttpUrl("https://loja.com/p")).isTrue();
        assertThat(WebUrls.isHttpUrl("HTTP://loja.com")).isTrue();
        assertThat(WebUrls.isHttpUrl("ftp://loja.com")).isFalse();
        assertThat(WebUrls.isHttpUrl("/relativo")).isFalse();
        assertThat(WebUrls.isHttpUrl("javascript:alert(1)")).isFalse();
        assertThat(WebUrls.isHttp(null)).isFalse();
    }

    @Test
    void shouldReturnLowerCaseHostWithoutWww() {
        assertThat(WebUrls.hostWithoutWww("https://WWW.Loja.com.br/p")).contains("loja.com.br");
        assertThat(WebUrls.hostWithoutWww("/sem-host")).isEmpty();
    }

    @Test
    void shouldDropQueryAndFragment() {
        assertThat(WebUrls.withoutQuery("https://loja.com/c/monitores?utm=x#topo"))
                .isEqualTo("https://loja.com/c/monitores");
        assertThat(WebUrls.withoutQuery("nao e url ://")).isEqualTo("nao e url ://");
    }

    @Test
    void shouldBuildSameCanonicalKeyForUrlVariations() {
        assertThat(WebUrls.canonicalKey("https://www.loja.com/produto/1/"))
                .isEqualTo(WebUrls.canonicalKey("https://loja.com/produto/1?ref=busca"))
                .isEqualTo("loja.com/produto/1");
    }
}
