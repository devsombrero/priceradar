package com.github.devsombrero.priceradar.adapter.out.ecommerce.store;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreDefinition;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Terabyte (terabyteshop.com.br).
 * Blocked: product pages answer HTTP 403 with a Cloudflare challenge.
 */
@Component
public class TerabyteStore extends EcommerceStore {

    public TerabyteStore() {
        super(new StoreDefinition(
                "terabyte",
                "Terabyte",
                List.of(
                    "terabyteshop.com.br"
                ),
                List.of(
                    "^/produto/\\d+"
                ),
                List.of(
                    "\\s*[|\\-]\\s*Terabyte(?:\\s*shop)?.*$"
                ),
                false,
                new StoreSelectors(
                        List.of(
                            "h1.tit-prod",
                            "h1"
                        ),
                        List.of(
                            "#valVista",
                            ".valVista"
                        ),
                        List.of(
                            "#bigimg",
                            ".zoomImg"
                        ),
                        List.of(
                            "#descricao"
                        )
                )
        ));
    }

    @Override
    protected List<String> searchSites() {
        return List.of("terabyteshop.com.br/produto");
    }
}
