package com.github.devsombrero.priceradar.adapter.in.web.mapper;

import com.github.devsombrero.priceradar.adapter.in.web.dto.DescriptionParagraphView;
import com.github.devsombrero.priceradar.adapter.in.web.dto.PageLinkView;
import com.github.devsombrero.priceradar.adapter.in.web.dto.PaginationView;
import com.github.devsombrero.priceradar.adapter.in.web.dto.ProductDetailsView;
import com.github.devsombrero.priceradar.adapter.in.web.dto.ProductSearchView;
import com.github.devsombrero.priceradar.adapter.in.web.formatter.DescriptionFormatter;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchPage;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.model.Offer;
import com.github.devsombrero.priceradar.domain.model.Product;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Locale;

@Component
public class ProductViewMapper {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final int CARD_DESCRIPTION_LENGTH = 110;
    private static final int PAGE_WINDOW = 2;
    private static final DateTimeFormatter CHECKED_AT_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm", PT_BR);

    private final DescriptionFormatter descriptionFormatter;

    public ProductViewMapper(DescriptionFormatter descriptionFormatter) {
        this.descriptionFormatter = descriptionFormatter;
    }

    public ProductSearchView toSearchView(ProductSearchResult result, String query) {
        return toSearchView(result, query, 1);
    }

    public ProductSearchView toSearchView(ProductSearchResult result, String query, int page) {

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
                detailsUrl(product, query, page)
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
        return searchUrl(query, 1);
    }

    public String searchUrl(String query, int page) {

        if (query == null || query.isBlank()) {
            return "/";
        }

        UriComponentsBuilder builder = UriComponentsBuilder.fromPath("/search")
                .queryParam("q", query.strip());

        if (page > 1) {
            builder.queryParam("page", page);
        }

        return builder.encode().toUriString();
    }

    /**
     * Pager with first, last and the pages around the current one:
     * 1 … 4 5 [6] 7 8 … 12
     */
    public PaginationView toPaginationView(ProductSearchPage page, String query) {

        int totalPages = page.totalPages();
        int current = page.page();
        List<PageLinkView> links = new ArrayList<>();

        int from = Math.max(1, current - PAGE_WINDOW);
        int to = Math.min(totalPages, current + PAGE_WINDOW);

        if (from > 1) {
            links.add(pageLink(1, current, query));
            if (from > 2) {
                links.add(PageLinkView.separator());
            }
        }

        for (int number = from; number <= to; number++) {
            links.add(pageLink(number, current, query));
        }

        if (to < totalPages) {
            if (to < totalPages - 1) {
                links.add(PageLinkView.separator());
            }
            links.add(pageLink(totalPages, current, query));
        }

        int firstItem = page.totalItems() == 0 ? 0 : (current - 1) * page.pageSize() + 1;
        int lastItem = firstItem == 0 ? 0 : firstItem + page.items().size() - 1;

        return new PaginationView(
                current,
                totalPages,
                firstItem,
                lastItem,
                page.totalItems(),
                page.hasPrevious() ? searchUrl(query, current - 1) : null,
                page.hasNext() ? searchUrl(query, current + 1) : null,
                links
        );
    }

    private PageLinkView pageLink(int number, int current, String query) {
        return new PageLinkView(number, searchUrl(query, number), number == current, false);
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

    private String detailsUrl(Product product, String query, int page) {

        UriComponentsBuilder builder = UriComponentsBuilder
                .fromPath("/products/{id}");

        if (query != null && !query.isBlank()) {
            builder.queryParam("q", query.strip());

            if (page > 1) {
                builder.queryParam("page", page);
            }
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
