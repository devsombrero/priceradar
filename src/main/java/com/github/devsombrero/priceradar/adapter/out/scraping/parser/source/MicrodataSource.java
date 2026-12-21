package com.github.devsombrero.priceradar.adapter.out.scraping.parser.source;

import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.PriceNormalizer;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.List;

import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.absoluteUrl;
import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.clean;
import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.normalizeCurrency;

/**
 * Reads schema.org microdata (itemprop). Name and description are only
 * taken inside a Product scope; image and price anywhere in the page.
 */
public class MicrodataSource implements PageDataSource {

    private static final List<String> VALUE_ATTRIBUTES = List.of("content", "src", "href");

    private final PriceNormalizer priceNormalizer;

    public MicrodataSource(PriceNormalizer priceNormalizer) {
        this.priceNormalizer = priceNormalizer;
    }

    @Override
    public ScrapedProduct read(Document document) {

        Element scope = document.selectFirst("[itemtype~=(?i)schema.org/Product]");
        Element root = scope != null ? scope : document;

        return new ScrapedProduct(
                scope == null ? null : itemprop(scope, "name"),
                scope == null ? null : itemprop(scope, "description"),
                absoluteUrl(document, itemprop(root, "image")),
                priceNormalizer.normalize(itemprop(root, "price")).orElse(null),
                normalizeCurrency(itemprop(root, "priceCurrency"))
        );
    }

    private String itemprop(Element root, String property) {

        Element element = root.selectFirst("[itemprop=" + property + "]");

        if (element == null) {
            return null;
        }

        for (String attribute : VALUE_ATTRIBUTES) {
            if (element.hasAttr(attribute)) {
                return clean(element.attr(attribute));
            }
        }

        return clean(element.text());
    }
}
