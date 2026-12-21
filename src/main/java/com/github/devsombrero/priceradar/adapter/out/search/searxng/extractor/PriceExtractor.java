package com.github.devsombrero.priceradar.adapter.out.search.searxng.extractor;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class PriceExtractor {

    private static final Pattern PRICE_PATTERN = Pattern.compile(
            "R\\$\\s*([0-9]{1,3}(?:\\.[0-9]{3})+(?:,[0-9]{2})?|[0-9]+(?:,[0-9]{2})?)",
            Pattern.CASE_INSENSITIVE
    );

    public Optional<BigDecimal> extract(
            String title,
            String description
    ) {

        String text = title + " "
                + (description == null ? "" : description);

        Matcher matcher = PRICE_PATTERN.matcher(text);

        if (!matcher.find()) {
            return Optional.empty();
        }

        String normalizedPrice = matcher.group(1)
                .replace(".", "")
                .replace(",", ".");

        try {
            return Optional.of(new BigDecimal(normalizedPrice));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}