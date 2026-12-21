package com.github.devsombrero.priceradar.adapter.out.scraping.parser.source;

import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.PriceNormalizer;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.absoluteUrl;
import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.clean;
import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.firstNonNull;
import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.normalizeCurrency;

/**
 * Reads OpenGraph and product:* meta tags.
 */
public class MetaTagSource implements PageDataSource {

    private final PriceNormalizer priceNormalizer;

    public MetaTagSource(PriceNormalizer priceNormalizer) {
        this.priceNormalizer = priceNormalizer;
    }

    @Override
    public ScrapedProduct read(Document document) {

        String price = firstNonNull(
                meta(document, "product:price:amount"),
                meta(document, "og:price:amount")
        );

        String currency = firstNonNull(
                meta(document, "product:price:currency"),
                meta(document, "og:price:currency")
        );

        return new ScrapedProduct(
                meta(document, "og:title"),
                firstNonNull(
                        meta(document, "og:description"),
                        meta(document, "description")
                ),
                absoluteUrl(document, meta(document, "og:image")),
                priceNormalizer.normalize(price).orElse(null),
                normalizeCurrency(currency)
        );
    }

    private String meta(Document document, String key) {

        Element element = document.selectFirst(
                "meta[property=" + key + "], meta[name=" + key + "]"
        );

        return element == null ? null : clean(element.attr("content"));
    }
}
