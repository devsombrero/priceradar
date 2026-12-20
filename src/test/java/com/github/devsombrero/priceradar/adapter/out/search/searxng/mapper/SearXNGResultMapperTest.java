package com.github.devsombrero.priceradar.adapter.out.search.searxng.mapper;

import com.github.devsombrero.priceradar.adapter.out.search.searxng.extractor.PriceExtractor;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.model.Offer;
import com.github.devsombrero.priceradar.domain.model.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import static com.github.devsombrero.priceradar.mock.SearXNGMockData.CONTENT;
import static com.github.devsombrero.priceradar.mock.SearXNGMockData.CURRENCY;
import static com.github.devsombrero.priceradar.mock.SearXNGMockData.IMAGE_URL;
import static com.github.devsombrero.priceradar.mock.SearXNGMockData.STORE_NAME;
import static com.github.devsombrero.priceradar.mock.SearXNGMockData.TITLE;
import static com.github.devsombrero.priceradar.mock.SearXNGMockData.URL;
import static com.github.devsombrero.priceradar.mock.SearXNGMockData.rawResult;
import static com.github.devsombrero.priceradar.mock.SearXNGMockData.rawResultWithUrl;
import static org.assertj.core.api.Assertions.assertThat;

class SearXNGResultMapperTest {

    private final SearXNGResultMapper mapper =
            new SearXNGResultMapper(new PriceExtractor(), CURRENCY);

    @Test
    void shouldMapResultToProductAndOffer() {
        LocalDateTime before = LocalDateTime.now();

        ProductSearchResult result =
                mapper.toProductSearchResult(rawResult()).orElseThrow();

        Product product = result.product();
        Offer offer = result.offer();

        assertThat(product.getId()).isNotNull();
        assertThat(product.getName()).isEqualTo(TITLE);
        assertThat(product.getDescription()).isEqualTo(CONTENT);
        assertThat(product.getImageUrl()).isEqualTo(IMAGE_URL);

        assertThat(offer.getId()).isNotNull().isNotEqualTo(product.getId());
        assertThat(offer.getProductId()).isEqualTo(product.getId());
        assertThat(offer.getStoreName()).isEqualTo(STORE_NAME);
        assertThat(offer.getProductUrl()).isEqualTo(URL);
        assertThat(offer.getCurrentPrice()).isEqualByComparingTo("4599.90");
        assertThat(offer.getCurrency()).isEqualTo(CURRENCY);
        assertThat(offer.getLastCheckedAt()).isAfterOrEqualTo(before);
    }

    @Test
    void shouldGenerateNewIdsForEachMapping() {
        ProductSearchResult first =
                mapper.toProductSearchResult(rawResult()).orElseThrow();
        ProductSearchResult second =
                mapper.toProductSearchResult(rawResult()).orElseThrow();

        assertThat(first.product().getId())
                .isNotEqualTo(second.product().getId());
    }

    @Test
    void shouldStripTextFields() {
        Map<String, Object> raw = rawResult();
        raw.put("title", "  Notebook R$ 100,00  ");
        raw.put("url", "  https://loja.com/n  ");
        raw.put("content", "  descricao  ");

        ProductSearchResult result =
                mapper.toProductSearchResult(raw).orElseThrow();

        assertThat(result.product().getName()).isEqualTo("Notebook R$ 100,00");
        assertThat(result.product().getDescription()).isEqualTo("descricao");
        assertThat(result.offer().getProductUrl()).isEqualTo("https://loja.com/n");
    }

    @Test
    void shouldUsePriceFromContentWhenTitleHasNone() {
        Map<String, Object> raw = rawResult();
        raw.put("title", "Notebook Gamer");
        raw.put("content", "Por R$ 3.000,00");

        ProductSearchResult result =
                mapper.toProductSearchResult(raw).orElseThrow();

        assertThat(result.offer().getCurrentPrice()).isEqualByComparingTo("3000.00");
    }

    @Test
    void shouldAllowMissingOptionalFields() {
        Map<String, Object> raw = rawResult();
        raw.remove("content");
        raw.remove("img_src");

        ProductSearchResult result =
                mapper.toProductSearchResult(raw).orElseThrow();

        assertThat(result.product().getDescription()).isNull();
        assertThat(result.product().getImageUrl()).isNull();
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "https://www.loja.com.br/p, loja.com.br",
            "https://WWW.Loja.COM/p,    loja.com",
            "http://shop.loja.com/p,    shop.loja.com",
            "https://loja.com:8443/p,   loja.com"
    })
    void shouldExtractStoreNameFromHost(String url, String expectedStore) {
        ProductSearchResult result =
                mapper.toProductSearchResult(rawResultWithUrl(url)).orElseThrow();

        assertThat(result.offer().getStoreName()).isEqualTo(expectedStore);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "   ",
            "ftp://loja.com/p",
            "loja.com/p",
            "/relative/path",
            "https://",
            "https://loja .com/p"
    })
    void shouldReturnEmptyWhenUrlIsInvalid(String url) {
        assertThat(mapper.toProductSearchResult(rawResultWithUrl(url))).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldReturnEmptyWhenTitleIsMissing(String title) {
        Map<String, Object> raw = rawResult();
        raw.put("title", title);

        assertThat(mapper.toProductSearchResult(raw)).isEmpty();
    }

    @Test
    void shouldReturnEmptyWhenTitleIsNotString() {
        Map<String, Object> raw = rawResult();
        raw.put("title", 123);

        assertThat(mapper.toProductSearchResult(raw)).isEmpty();
    }

    @Test
    void shouldReturnEmptyWhenNoPriceFound() {
        Map<String, Object> raw = rawResult();
        raw.put("title", "Notebook Gamer");
        raw.put("content", "Sem preco");

        assertThat(mapper.toProductSearchResult(raw)).isEmpty();
    }

    @Test
    void shouldReturnEmptyWhenPriceIsZero() {
        Map<String, Object> raw = rawResult();
        raw.put("title", "Notebook R$ 0,00");

        assertThat(mapper.toProductSearchResult(raw)).isEmpty();
    }

    @Test
    void shouldUseConfiguredCurrency() {
        SearXNGResultMapper usdMapper =
                new SearXNGResultMapper(new PriceExtractor(), "USD");

        ProductSearchResult result =
                usdMapper.toProductSearchResult(rawResult()).orElseThrow();

        assertThat(result.offer().getCurrency()).isEqualTo("USD");
        assertThat(result.offer().getCurrentPrice())
                .isEqualByComparingTo(new BigDecimal("4599.90"));
    }
}
