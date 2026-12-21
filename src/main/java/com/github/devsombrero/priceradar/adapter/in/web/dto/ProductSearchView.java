package com.github.devsombrero.priceradar.adapter.in.web.dto;

import java.io.Serial;
import java.io.Serializable;

public class ProductSearchView implements Serializable {

    @Serial
    private static final long serialVersionUID = 2L;

    private final String id;
    private final String name;
    private final String shortDescription;
    private final String imageUrl;
    private final String storeName;
    private final String productUrl;
    private final String formattedPrice;
    private final String detailsUrl;
    private final boolean imageAvailable;
    private final boolean descriptionAvailable;

    public ProductSearchView(
            String id,
            String name,
            String shortDescription,
            String imageUrl,
            String storeName,
            String productUrl,
            String formattedPrice,
            String detailsUrl
    ) {
        this.id = id;
        this.name = name;
        this.shortDescription = shortDescription;
        this.imageUrl = imageUrl;
        this.storeName = storeName;
        this.productUrl = productUrl;
        this.formattedPrice = formattedPrice;
        this.detailsUrl = detailsUrl;
        this.imageAvailable = imageUrl != null && !imageUrl.isBlank();
        this.descriptionAvailable =
                shortDescription != null && !shortDescription.isBlank();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getShortDescription() {
        return shortDescription;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getStoreName() {
        return storeName;
    }

    public String getProductUrl() {
        return productUrl;
    }

    public String getFormattedPrice() {
        return formattedPrice;
    }

    public String getDetailsUrl() {
        return detailsUrl;
    }

    public boolean isImageAvailable() {
        return imageAvailable;
    }

    public boolean isDescriptionAvailable() {
        return descriptionAvailable;
    }
}
