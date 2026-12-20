package com.github.devsombrero.priceradar.adapter.in.web.dto;

import java.io.Serial;
import java.io.Serializable;

public class ProductSearchView implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String name;
    private final String description;
    private final String imageUrl;
    private final String storeName;
    private final String productUrl;
    private final String formattedPrice;
    private final boolean imageAvailable;
    private final boolean descriptionAvailable;

    public ProductSearchView(
            String name,
            String description,
            String imageUrl,
            String storeName,
            String productUrl,
            String formattedPrice
    ) {
        this.name = name;
        this.description = description;
        this.imageUrl = imageUrl;
        this.storeName = storeName;
        this.productUrl = productUrl;
        this.formattedPrice = formattedPrice;
        this.imageAvailable = imageUrl != null && !imageUrl.isBlank();
        this.descriptionAvailable =
                description != null && !description.isBlank();
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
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

    public boolean isImageAvailable() {
        return imageAvailable;
    }

    public boolean isDescriptionAvailable() {
        return descriptionAvailable;
    }
}