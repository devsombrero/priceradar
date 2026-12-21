package com.github.devsombrero.priceradar.adapter.out.ecommerce.store;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreDefinition;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Fast Shop (fastshop.com.br).
 * Not verified against live pages: relies on JSON-LD / meta tags.
 */
@Component
public class FastShopStore extends EcommerceStore {

    public FastShopStore() {
        super(new StoreDefinition(
                "fastshop",
                "Fast Shop",
                List.of(
                    "fastshop.com.br"
                ),
                List.of(
                    "^/web/p/d/[^/]+",
                    "/[^/]+/p/?$"
                ),
                List.of(
                    "\\s*[|\\-]\\s*Fast\\s*Shop.*$"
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
