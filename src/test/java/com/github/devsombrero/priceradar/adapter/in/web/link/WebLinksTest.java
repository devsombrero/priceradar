package com.github.devsombrero.priceradar.adapter.in.web.link;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WebLinksTest {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Test
    void shouldBuildSearchLinkOmittingFirstPage() {
        assertThat(WebLinks.search(" monitor gamer ", 1)).isEqualTo("/search?q=monitor%20gamer");
        assertThat(WebLinks.search("tv", 3)).isEqualTo("/search?q=tv&page=3");
        assertThat(WebLinks.search(" ", 2)).isEqualTo("/");
        assertThat(WebLinks.search(null, 2)).isEqualTo("/");
    }

    @Test
    void shouldBuildDetailsLinkKeepingQueryAndPage() {
        assertThat(WebLinks.productDetails(ID, "tv", 2))
                .isEqualTo("/products/" + ID + "?q=tv&page=2");
        assertThat(WebLinks.productDetails(ID, "tv", 1)).isEqualTo("/products/" + ID + "?q=tv");
        assertThat(WebLinks.productDetails(ID, null, 3)).isEqualTo("/products/" + ID);
    }
}
