package com.github.devsombrero.priceradar.adapter.out.ecommerce.store;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreDefinition;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Americanas (americanas.com.br).
 * Not verified against live pages: relies on JSON-LD / meta tags.
 */
@Component
public class AmericanasStore extends EcommerceStore {

    public AmericanasStore() {
        super(new StoreDefinition(
                "americanas",
                "Americanas",
                List.of(
                    "americanas.com.br"
                ),
                List.of(
                    "^/produto/\\d+",
                    "/[^/]+/p/?$"
                ),
                List.of(
                    "\\s*[|\\-]\\s*Americanas.*$"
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
