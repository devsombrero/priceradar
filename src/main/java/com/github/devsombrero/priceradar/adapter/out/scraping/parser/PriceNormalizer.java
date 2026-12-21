package com.github.devsombrero.priceradar.adapter.out.scraping.parser;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Converts raw price text from structured data into BigDecimal.
 * Accepts "1299.90", "1299,90", "1.299,90", "1,299.90" and "R$ 1.299,90".
 */
@Component
public class PriceNormalizer {

    public Optional<BigDecimal> normalize(String rawPrice) {

        if (rawPrice == null || rawPrice.contains("-")) {
            // negative values and ranges ("10-20") are not a single price
            return Optional.empty();
        }

        String digits = rawPrice.replaceAll("[^0-9.,]", "");

        if (digits.isEmpty() || !digits.matches(".*[0-9].*")) {
            return Optional.empty();
        }

        int lastDot = digits.lastIndexOf('.');
        int lastComma = digits.lastIndexOf(',');
        String normalized;

        if (lastDot >= 0 && lastComma >= 0) {
            normalized = lastComma > lastDot
                    ? digits.replace(".", "").replace(',', '.')
                    : digits.replace(",", "");
        } else if (lastComma >= 0) {
            normalized = hasSingleSeparator(digits, ',')
                    ? digits.replace(',', '.')
                    : digits.replace(",", "");
        } else if (lastDot >= 0) {
            normalized = hasSingleSeparator(digits, '.')
                    ? digits
                    : digits.replace(".", "");
        } else {
            normalized = digits;
        }

        try {
            BigDecimal price = new BigDecimal(normalized);
            return price.signum() > 0 ? Optional.of(price) : Optional.empty();
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private boolean hasSingleSeparator(String value, char separator) {
        return value.indexOf(separator) == value.lastIndexOf(separator);
    }
}
