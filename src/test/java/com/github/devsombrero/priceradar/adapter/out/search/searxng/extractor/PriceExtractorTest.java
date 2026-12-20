package com.github.devsombrero.priceradar.adapter.out.search.searxng.extractor;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PriceExtractorTest {

    private final PriceExtractor priceExtractor = new PriceExtractor();

    @Test
    void shouldConvertBrazilianPriceToBigDecimal() {
        assertThat(priceExtractor.extract("Notebook R$ 1.299,90", null))
                .contains(new BigDecimal("1299.90"));
    }

    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @CsvSource(delimiter = '|', value = {
            "R$ 1.299,90        | 1299.90",
            "R$1.299,90         | 1299.90",
            "R$ 1.234.567,89    | 1234567.89",
            "R$ 1.299           | 1299",
            "R$ 999,99          | 999.99",
            "R$ 12999,90        | 12999.90",
            "R$ 15              | 15",
            "r$ 10,50           | 10.50",
            "Por apenas R$ 89,00 à vista | 89.00"
    })
    void shouldExtractPriceFormats(String title, String expected) {
        assertThat(priceExtractor.extract(title, null))
                .contains(new BigDecimal(expected));
    }

    @Test
    void shouldExtractPriceFromDescriptionWhenTitleHasNone() {
        assertThat(priceExtractor.extract("Smart TV 55", "Oferta R$ 2.499,00"))
                .contains(new BigDecimal("2499.00"));
    }

    @Test
    void shouldPreferPriceFromTitle() {
        assertThat(priceExtractor.extract("TV R$ 2.000,00", "Antes R$ 3.000,00"))
                .contains(new BigDecimal("2000.00"));
    }

    @Test
    void shouldReturnFirstPriceWhenTextHasMany() {
        assertThat(priceExtractor.extract("De R$ 300,00 por R$ 250,00", null))
                .contains(new BigDecimal("300.00"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Notebook sem preco",
            "Notebook 1.299,90",
            "US$ abc",
            "R$ ",
            ""
    })
    void shouldReturnEmptyWhenNoPriceFound(String title) {
        assertThat(priceExtractor.extract(title, null)).isEmpty();
    }

    @Test
    void shouldReturnEmptyWhenTitleIsNullAndDescriptionHasNoPrice() {
        assertThat(priceExtractor.extract(null, "sem preco")).isEmpty();
    }
}
