package com.github.devsombrero.priceradar.adapter.out.ecommerce.store;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreDefinition;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Mercado Livre (mercadolivre.com.br).
 * Blocked: product pages redirect to a captcha wall (/captcha/wall/web-risk-verification).
 * Official alternative: the Mercado Livre API, which requires an OAuth token.
 */
@Component
public class MercadoLivreStore extends EcommerceStore {

    public MercadoLivreStore() {
        super(new StoreDefinition(
                "mercadolivre",
                "Mercado Livre",
                List.of(
                    "mercadolivre.com.br"
                ),
                List.of(
                    "/p/MLB\\d+",
                    "^/MLB-?\\d+"
                ),
                List.of(
                    "\\s*[|\\-]\\s*Mercado\\s*Livre.*$",
                    "\\s*[|\\-]\\s*Frete\\s+gr[aá]tis.*$"
                ),
                false,
                new StoreSelectors(
                        List.of(
                            ".ui-pdp-title"
                        ),
                        List.of(
                            "meta[itemprop=price]",
                            ".ui-pdp-price__second-line .andes-money-amount__fraction"
                        ),
                        List.of(
                            ".ui-pdp-gallery__figure img",
                            "figure.ui-pdp-gallery__figure img"
                        ),
                        List.of(
                            ".ui-pdp-description__content"
                        )
                )
        ));
    }
}
