package com.github.devsombrero.priceradar.adapter.in.web.mapper;

import com.github.devsombrero.priceradar.adapter.in.web.dto.DescriptionParagraphView;
import com.github.devsombrero.priceradar.adapter.in.web.dto.ProductDetailsView;
import com.github.devsombrero.priceradar.adapter.in.web.dto.ProductSearchView;
import com.github.devsombrero.priceradar.adapter.in.web.formatter.DescriptionFormatter;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.model.Offer;
import com.github.devsombrero.priceradar.domain.model.Product;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Currency;
import java.util.List;
import java.util.Locale;

@Component
public class ProductViewMapper {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final int CARD_DESCRIPTION_LENGTH = 110;
    private static final DateTimeFormatter CHECKED_AT_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm", PT_BR);

    private final DescriptionFormatter descriptionFormatter;

    public ProductViewMapper(DescriptionFormatter descriptionFormatter) {
        this.descriptionFormatter = descriptionFormatter;
    }

    public ProductSearchView toSearchView(ProductSearchResult result, String query) {

        Product product = result.product();
        Offer offer = result.offer();

        return new ProductSearchView(
                product.getId().toString(),
                product.getName(),
                descriptionFormatter.summary(
                        product.getDescription(),
                        CARD_DESCRIPTION_LENGTH
                ),
                product.getImageUrl(),
                offer.getStoreName(),
                offer.getProductUrl(),
                formatPrice(offer.getCurrentPrice(), offer.getCurrency()),
                detailsUrl(product, query)
        );
    }

    public ProductDetailsView toDetailsView(ProductSearchResult result) {

        Product product = result.product();
        Offer offer = result.offer();

        List<DescriptionParagraphView> paragraphs = descriptionFormatter
                .paragraphs(product.getDescription())
                .stream()
                .map(this::toParagraphView)
                .toList();

        return new ProductDetailsView(
                product.getName(),
                product.getImageUrl(),
                offer.getStoreName(),
                offer.getProductUrl(),
                formatPrice(offer.getCurrentPrice(), offer.getCurrency()),
                formatCheckedAt(offer.getLastCheckedAt()),
                paragraphs
        );
    }

    public String searchUrl(String query) {

        if (query == null || query.isBlank()) {
            return "/";
        }

        return UriComponentsBuilder.fromPath("/search")
                .queryParam("q", query.strip())
                .encode()
                .toUriString();
    }

    public String formatPrice(BigDecimal price, String currencyCode) {

        NumberFormat formatter = NumberFormat.getCurrencyInstance(PT_BR);

        try {
            formatter.setCurrency(Currency.getInstance(currencyCode));
        } catch (IllegalArgumentException | NullPointerException exception) {
            // keep the locale default currency (BRL)
        }

        return formatter.format(price);
    }

    private String detailsUrl(Product product, String query) {

        UriComponentsBuilder builder = UriComponentsBuilder
                .fromPath("/products/{id}");

        if (query != null && !query.isBlank()) {
            builder.queryParam("q", query.strip());
        }

        return builder.encode()
                .buildAndExpand(product.getId())
                .toUriString();
    }

    private DescriptionParagraphView toParagraphView(String paragraph) {

        boolean bullet = paragraph.startsWith(DescriptionFormatter.BULLET_PREFIX);

        String text = bullet
                ? paragraph.substring(DescriptionFormatter.BULLET_PREFIX.length())
                : paragraph;

        return new DescriptionParagraphView(text, bullet);
    }

    private String formatCheckedAt(LocalDateTime checkedAt) {
        return checkedAt == null ? null : CHECKED_AT_FORMAT.format(checkedAt);
    }
}
