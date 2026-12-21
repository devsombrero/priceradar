package com.github.devsombrero.priceradar.adapter.out.ecommerce.store;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreDefinition;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Carrefour (carrefour.com.br).
 * Not verified against live pages: VTEX store, relies on JSON-LD / meta tags.
 */
@Component
public class CarrefourStore extends EcommerceStore {

    public CarrefourStore() {
        super(new StoreDefinition(
                "carrefour",
                "Carrefour",
                List.of(
                    "carrefour.com.br"
                ),
                List.of(
                    "/[^/]+/p/?$"
                ),
                List.of(
                    "\\s*[|\\-]\\s*Carrefour.*$"
                ),
                true,
                new StoreSelectors(
                        List.of(
                            "h1"
                        ),
                        List.of(),
                        List.of(),
                        List.of()
                )
        ));
    }
}
