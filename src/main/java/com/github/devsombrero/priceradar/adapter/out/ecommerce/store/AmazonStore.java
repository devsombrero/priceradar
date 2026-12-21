package com.github.devsombrero.priceradar.adapter.out.ecommerce.store;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreDefinition;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Amazon (amazon.com.br).
 * Verified: JSON-LD Product has the price, but og:title and og:image are generic
 * ("Amazon" and a share icon), so the page selectors take priority.
 */
@Component
public class AmazonStore extends EcommerceStore {

    public AmazonStore() {
        super(new StoreDefinition(
                "amazon",
                "Amazon",
                List.of(
                    "amazon.com.br"
                ),
                List.of(
                    "/(?:dp|gp/product|gp/aw/d)/[A-Z0-9]{10}"
                ),
                List.of(
                    "^\\s*Amazon\\.com\\.br\\s*:\\s*",
                    "\\s*[|:\\-]\\s*Amazon\\.com\\.br.*$"
                ),
                true,
                new StoreSelectors(
                        List.of(
                            "#productTitle"
                        ),
                        List.of(
                            "#corePrice_feature_div .a-price:not(.a-text-price) .a-offscreen",
                            ".priceToPay .a-offscreen",
                            "#price_inside_buybox",
                            "#apex_desktop .a-price .a-offscreen"
                        ),
                        List.of(
                            "#landingImage",
                            "#imgTagWrapperId img"
                        ),
                        List.of(
                            "#feature-bullets li",
                            "#productDescription"
                        )
                )
        ));
    }

    @Override
    protected List<String> searchSites() {
        return List.of("amazon.com.br/dp");
    }
}
