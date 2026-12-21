package com.github.devsombrero.priceradar.adapter.out.ecommerce.store;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreDefinition;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Pichau (pichau.com.br).
 * Blocked: product pages answer HTTP 403 with a Cloudflare challenge.
 * Product URLs are a single long slug (/monitor-gamer-...-24g50f); category
 * pages use short or nested paths (/monitores/monitores-gamer).
 */
@Component
public class PichauStore extends EcommerceStore {

    public PichauStore() {
        super(new StoreDefinition(
                "pichau",
                "Pichau",
                List.of(
                    "pichau.com.br"
                ),
                List.of(
                    "^/[a-z0-9]+(?:-[a-z0-9]+){4,}/?$"
                ),
                List.of(
                    "\\s*[|\\-]\\s*Pichau.*$"
                ),
                false,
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
