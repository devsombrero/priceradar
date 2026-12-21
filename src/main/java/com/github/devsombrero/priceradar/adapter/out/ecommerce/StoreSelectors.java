package com.github.devsombrero.priceradar.adapter.out.ecommerce;

import java.util.List;

/**
 * CSS selectors for product fields on a store's product page.
 * Selectors are tried in order; the first one that yields a value wins.
 */
public record StoreSelectors(
        List<String> name,
        List<String> price,
        List<String> image,
        List<String> description
) {

    public static final StoreSelectors NONE =
            new StoreSelectors(List.of(), List.of(), List.of(), List.of());

    public StoreSelectors {
        name = name == null ? List.of() : List.copyOf(name);
        price = price == null ? List.of() : List.copyOf(price);
        image = image == null ? List.of() : List.copyOf(image);
        description = description == null ? List.of() : List.copyOf(description);
    }

    public boolean isEmpty() {
        return name.isEmpty() && price.isEmpty() && image.isEmpty() && description.isEmpty();
    }
}
