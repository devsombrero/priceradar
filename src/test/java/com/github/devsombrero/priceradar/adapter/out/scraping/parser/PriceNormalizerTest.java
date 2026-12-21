package com.github.devsombrero.priceradar.adapter.out.scraping.parser;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class PriceNormalizerTest {

    private final PriceNormalizer priceNormalizer = new PriceNormalizer();

    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @CsvSource(delimiter = '|', value = {
            "1299.90          | 1299.90",
            "1299,90          | 1299.90",
            "1.299,90         | 1299.90",
            "1,299.90         | 1299.90",
            "1.234.567,89     | 1234567.89",
            "1,234,567.89     | 1234567.89",
            "1.234.567        | 1234567",
            "R$ 1.299,90      | 1299.90",
            "BRL 89.9         | 89.9",
            "2499             | 2499",
            "' 15,00 '        | 15.00"
    })
    void shouldNormalizePriceFormats(String raw, String expected) {
        assertThat(priceNormalizer.normalize(raw))
                .contains(new BigDecimal(expected));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "abc", "R$", ".,", "0", "0,00", "-10.00"})
    void shouldReturnEmptyForInvalidOrNonPositivePrices(String raw) {
        assertThat(priceNormalizer.normalize(raw)).isEmpty();
    }
}
