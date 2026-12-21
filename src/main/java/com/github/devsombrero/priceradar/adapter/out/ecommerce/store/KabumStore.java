package com.github.devsombrero.priceradar.adapter.out.ecommerce.store;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreDefinition;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * KaBuM! (kabum.com.br).
 * Verified: product pages expose JSON-LD Product with Offer price.
 */
@Component
public class KabumStore extends EcommerceStore {

    private static final String BASE_URL = "https://www.kabum.com.br";

    /** Category trees (/computadores/monitores/monitor-gamer) and /busca/{term}. */
    private static final Pattern LISTING_PATH =
            Pattern.compile("^/(?:busca/[^/]+|[a-z0-9-]+(?:/[a-z0-9-]+){0,4})/?$");

    private static final Pattern NON_LISTING_PATH = Pattern.compile(
            "^/(?:produto|login|cadastro|minha-conta|carrinho|checkout|cupons|ajuda|"
                    + "institucional|hotsite|atendimento|blog)(?:/|$)");

    public KabumStore() {
        super(new StoreDefinition(
                "kabum",
                "KaBuM!",
                List.of(
                    "kabum.com.br"
                ),
                List.of(
                    "^/produto/\\d+"
                ),
                List.of(
                    "\\s*[|\\-]\\s*KaBuM!?\\s*$",
                    "\\s+KaBuM!?\\s*$"
                ),
                true,
                new StoreSelectors(
                        List.of(
                            "h1"
                        ),
                        List.of(
                            "h4.finalPrice",
                            ".finalPrice"
                        ),
                        List.of(),
                        List.of(
                            "#description",
                            "#iframeContainer"
                        )
                )
        ));
    }

    @Override
    protected List<String> searchSites() {
        return List.of("kabum.com.br/produto");
    }

    /**
     * /busca/{term} redirects to the matching category page, allowed by robots.txt
     * (only "/busca/*?" is disallowed, so no query string is added).
     */
    @Override
    public Optional<String> searchPageUrl(String query) {

        String term = slug(query);

        return term.isEmpty()
                ? Optional.empty()
                : Optional.of(BASE_URL + "/busca/" + term);
    }

    @Override
    public boolean isListingUrl(URI uri) {

        if (uri == null || !matchesHost(uri.getHost()) || isProductUrl(uri)) {
            return false;
        }

        String path = uri.getPath() == null ? "" : uri.getPath();

        return LISTING_PATH.matcher(path).matches()
                && !NON_LISTING_PATH.matcher(path).find()
                && !path.equals("/");
    }
}
