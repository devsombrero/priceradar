package com.github.devsombrero.priceradar.adapter.in.web.mapper;

import com.github.devsombrero.priceradar.adapter.in.web.dto.DescriptionParagraphView;
import com.github.devsombrero.priceradar.adapter.in.web.dto.ProductDetailsView;
import com.github.devsombrero.priceradar.adapter.in.web.dto.ProductSearchView;
import com.github.devsombrero.priceradar.adapter.in.web.formatter.DescriptionFormatter;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static com.github.devsombrero.priceradar.mock.ProductMockData.searchResult;
import static org.assertj.core.api.Assertions.assertThat;

class ProductViewMapperTest {

    private final ProductViewMapper mapper =
            new ProductViewMapper(new DescriptionFormatter());

    @Test
    void shouldMapSearchViewWithShortCleanDescription() {
        ProductSearchResult result = searchResult("loja.com", "https://loja.com/p");
        result.product().setDescription(
                "<p>Smart TV 4K com HDR10 e Dolby Vision, sistema operacional "
                        + "inteligente, três entradas HDMI e Wi-Fi integrado para streaming</p>");

        ProductSearchView view = mapper.toSearchView(result, "smart tv");

        assertThat(view.getId()).isEqualTo(result.product().getId().toString());
        assertThat(view.getName()).isEqualTo(result.product().getName());
        assertThat(view.getStoreName()).isEqualTo("loja.com");
        assertThat(view.getProductUrl()).isEqualTo("https://loja.com/p");
        assertThat(view.getShortDescription())
                .doesNotContain("<p>")
                .endsWith("…")
                .hasSizeLessThanOrEqualTo(111);
        assertThat(view.isDescriptionAvailable()).isTrue();
    }

    @Test
    void shouldBuildEncodedDetailsUrlWithQuery() {
        ProductSearchResult result = searchResult();

        ProductSearchView view = mapper.toSearchView(result, "  monitor 144hz & cia ");

        assertThat(view.getDetailsUrl()).isEqualTo(
                "/products/" + result.product().getId() + "?q=monitor%20144hz%20%26%20cia");
    }

    @Test
    void shouldBuildDetailsUrlWithoutQuery() {
        ProductSearchResult result = searchResult();

        assertThat(mapper.toSearchView(result, null).getDetailsUrl())
                .isEqualTo("/products/" + result.product().getId());
    }

    @Test
    void shouldFormatPriceInBrazilianReal() {
        ProductSearchResult result = searchResult();

        assertThat(mapper.toSearchView(result, "tv").getFormattedPrice())
                .isEqualTo("R$\u00A02.999,90");
    }

    @Test
    void shouldFormatOtherCurrencies() {
        assertThat(mapper.formatPrice(new BigDecimal("10.5"), "USD"))
                .isEqualTo("US$\u00A010,50");
    }

    @Test
    void shouldFallbackToDefaultCurrencyWhenCodeIsInvalid() {
        assertThat(mapper.formatPrice(new BigDecimal("10"), "XYZW"))
                .isEqualTo("R$\u00A010,00");
        assertThat(mapper.formatPrice(new BigDecimal("10"), null))
                .isEqualTo("R$\u00A010,00");
    }

    @Test
    void shouldMapDetailsViewWithFormattedParagraphs() {
        ProductSearchResult result = searchResult();
        result.product().setDescription(
                "<p>Fun\\u00e7\\u00e3o turbo</p><ul><li>Wi-Fi</li><li>USB-C</li></ul>");
        result.offer().setLastCheckedAt(LocalDateTime.of(2026, 12, 20, 14, 5));

        ProductDetailsView view = mapper.toDetailsView(result);

        assertThat(view.getName()).isEqualTo(result.product().getName());
        assertThat(view.getFormattedPrice()).isEqualTo("R$\u00A02.999,90");
        assertThat(view.getLastCheckedAt()).isEqualTo("20/12/2026 às 14:05");
        assertThat(view.isDescriptionAvailable()).isTrue();
        assertThat(view.getDescriptionParagraphs())
                .extracting(DescriptionParagraphView::getText, DescriptionParagraphView::isBullet)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("Função turbo", false),
                        org.assertj.core.groups.Tuple.tuple("Wi-Fi", true),
                        org.assertj.core.groups.Tuple.tuple("USB-C", true)
                );
    }

    @Test
    void shouldMapDetailsViewWithoutDescriptionOrCheckDate() {
        ProductSearchResult result = searchResult();
        result.product().setDescription(null);

        ProductDetailsView view = mapper.toDetailsView(result);

        assertThat(view.isDescriptionAvailable()).isFalse();
        assertThat(view.getDescriptionParagraphs()).isEmpty();
        assertThat(view.getLastCheckedAt()).isNull();
    }

    @Test
    void shouldBuildSearchUrl() {
        assertThat(mapper.searchUrl("monitor gamer")).isEqualTo("/search?q=monitor%20gamer");
        assertThat(mapper.searchUrl(" ")).isEqualTo("/");
        assertThat(mapper.searchUrl(null)).isEqualTo("/");
    }
}
