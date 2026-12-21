package com.github.devsombrero.priceradar.adapter.out.ecommerce.store;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreDefinition;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.VtexStore;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * WAZ (waz.com.br), VTEX.
 * Verified: search page renders a JSON-LD ItemList with prices and stock.
 */
@Component
public class WazStore extends VtexStore {

    public WazStore() {
        super(new StoreDefinition(
                "waz",
                "WAZ",
                List.of(
                    "waz.com.br"
                ),
                List.of(
                    "/[^/]+/p/?$"
                ),
                List.of(
                    "\\s*[|\\-]\\s*WAZ.*$"
                ),
                true,
                StoreSelectors.NONE
        ), "https://www.waz.com.br");
    }
}
