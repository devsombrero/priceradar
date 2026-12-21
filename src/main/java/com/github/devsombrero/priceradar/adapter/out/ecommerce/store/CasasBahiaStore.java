package com.github.devsombrero.priceradar.adapter.out.ecommerce.store;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreDefinition;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Casas Bahia (casasbahia.com.br).
 * Not verified against live pages: relies on JSON-LD / meta tags.
 */
@Component
public class CasasBahiaStore extends EcommerceStore {

    public CasasBahiaStore() {
        super(new StoreDefinition(
                "casasbahia",
                "Casas Bahia",
                List.of(
                    "casasbahia.com.br"
                ),
                List.of(
                    "/p/\\d+"
                ),
                List.of(
                    "\\s*[|\\-]\\s*Casas\\s*Bahia.*$"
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
