package com.github.devsombrero.priceradar.adapter.out.ecommerce.store;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreDefinition;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Magalu (magazineluiza.com.br).
 * Blocked: product pages answer HTTP 403 to automated clients.
 */
@Component
public class MagaluStore extends EcommerceStore {

    public MagaluStore() {
        super(new StoreDefinition(
                "magalu",
                "Magalu",
                List.of(
                    "magazineluiza.com.br"
                ),
                List.of(
                    "/p/[a-z0-9]{6,}(?:/|$)"
                ),
                List.of(
                    "\\s*[|\\-]\\s*(?:Magazine\\s*Luiza|Magalu).*$"
                ),
                false,
                new StoreSelectors(
                        List.of(
                            "[data-testid=heading-product-title]",
                            "h1"
                        ),
                        List.of(
                            "[data-testid=price-value]"
                        ),
                        List.of(
                            "[data-testid=image-selected-thumbnail]"
                        ),
                        List.of(
                            "[data-testid=rich-content-container]"
                        )
                )
        ));
    }
}
