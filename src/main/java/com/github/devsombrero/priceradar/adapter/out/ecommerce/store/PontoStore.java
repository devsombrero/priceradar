package com.github.devsombrero.priceradar.adapter.out.ecommerce.store;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreDefinition;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Ponto (pontofrio.com.br, ponto.com.br).
 * Not verified against live pages: relies on JSON-LD / meta tags.
 */
@Component
public class PontoStore extends EcommerceStore {

    public PontoStore() {
        super(new StoreDefinition(
                "ponto",
                "Ponto",
                List.of(
                    "pontofrio.com.br",
                    "ponto.com.br"
                ),
                List.of(
                    "/p/\\d+"
                ),
                List.of(
                    "\\s*[|\\-]\\s*(?:Ponto\\s*Frio|Pontofrio|Ponto)\\s*$",
                    "\\s*[|\\-]\\s*(?:Ponto\\s*Frio|Pontofrio|Ponto)\\s*[|\\-].*$"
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
