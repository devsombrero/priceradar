package com.github.devsombrero.priceradar.adapter.in.web.dto;

import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
public class ProductDetailsView implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String name;
    private final String imageUrl;
    private final String storeName;
    private final String productUrl;
    private final String formattedPrice;
    private final String lastCheckedAt;
    private final List<DescriptionParagraphView> descriptionParagraphs;
    private final boolean imageAvailable;
    private final boolean descriptionAvailable;

    public ProductDetailsView(
            String name,
            String imageUrl,
            String storeName,
            String productUrl,
            String formattedPrice,
            String lastCheckedAt,
            List<DescriptionParagraphView> descriptionParagraphs
    ) {
        this.name = name;
        this.imageUrl = imageUrl;
        this.storeName = storeName;
        this.productUrl = productUrl;
        this.formattedPrice = formattedPrice;
        this.lastCheckedAt = lastCheckedAt;
        this.descriptionParagraphs = descriptionParagraphs == null
                ? List.of()
                : List.copyOf(descriptionParagraphs);
        this.imageAvailable = imageUrl != null && !imageUrl.isBlank();
        this.descriptionAvailable = !this.descriptionParagraphs.isEmpty();
    }
}
