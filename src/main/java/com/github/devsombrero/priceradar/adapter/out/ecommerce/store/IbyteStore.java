package com.github.devsombrero.priceradar.adapter.out.ecommerce.store;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreDefinition;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.VtexStore;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * iByte (ibyte.com.br), VTEX.
 * Verified: search page renders a JSON-LD ItemList with prices and stock.
 */
@Component
public class IbyteStore extends VtexStore {

    public IbyteStore() {
        super(new StoreDefinition(
                "ibyte",
                "iByte",
                List.of(
                    "ibyte.com.br"
                ),
                List.of(
                    "/[^/]+/p/?$"
                ),
                List.of(
                    "\\s*[|\\-]\\s*i[Bb]yte.*$"
                ),
                true,
                StoreSelectors.NONE
        ), "https://www.ibyte.com.br");
    }
}
