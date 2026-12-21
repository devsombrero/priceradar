package com.github.devsombrero.priceradar.adapter.out.scraping.parser.source;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.PriceNormalizer;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Entities;
import org.jsoup.select.Elements;

import java.util.List;

import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.absoluteUrl;
import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.clean;
import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.selectAll;
import static com.github.devsombrero.priceradar.adapter.out.scraping.support.HtmlValues.selectFirst;

/**
 * Reads the CSS selectors configured for a known store.
 * For each field the first selector that matches wins; invalid selectors are ignored.
 */
public class StoreSelectorSource {

    private static final List<String> IMAGE_ATTRIBUTES =
            List.of("data-old-hires", "data-zoom-image", "data-src", "src", "content", "href");

    private final PriceNormalizer priceNormalizer;

    public StoreSelectorSource(PriceNormalizer priceNormalizer) {
        this.priceNormalizer = priceNormalizer;
    }

    public ScrapedProduct read(Document document, StoreSelectors selectors) {

        if (selectors == null || selectors.isEmpty()) {
            return ScrapedProduct.EMPTY;
        }

        String price = firstSelected(document, selectors.price());

        return new ScrapedProduct(
                firstSelected(document, selectors.name()),
                firstDescription(document, selectors.description()),
                absoluteUrl(document, firstImage(document, selectors.image())),
                priceNormalizer.normalize(price).orElse(null),
                null
        );
    }

    private String firstSelected(Document document, List<String> selectors) {

        for (String selector : selectors) {
            Element element = selectFirst(document, selector);

            if (element == null) {
                continue;
            }

            String value = element.hasAttr("content")
                    ? clean(element.attr("content"))
                    : clean(element.text());

            if (value != null) {
                return value;
            }
        }

        return null;
    }

    private String firstImage(Document document, List<String> selectors) {

        for (String selector : selectors) {
            Element element = selectFirst(document, selector);

            if (element == null) {
                continue;
            }

            for (String attribute : IMAGE_ATTRIBUTES) {
                String value = clean(element.attr(attribute));

                if (value != null && !value.startsWith("data:")) {
                    return value;
                }
            }
        }

        return null;
    }

    /**
     * A selector that matches many elements (e.g. "#feature-bullets li") becomes a list;
     * a single element keeps its HTML so the description formatter can keep its structure.
     */
    private String firstDescription(Document document, List<String> selectors) {

        for (String selector : selectors) {
            Elements elements = selectAll(document, selector);

            if (elements.isEmpty()) {
                continue;
            }

            String description = elements.size() == 1
                    ? clean(elements.first().html())
                    : toHtmlList(elements);

            if (description != null) {
                return description;
            }
        }

        return null;
    }

    private String toHtmlList(Elements elements) {

        StringBuilder list = new StringBuilder("<ul>");

        for (Element element : elements) {
            String text = clean(element.text());

            if (text != null) {
                list.append("<li>")
                        .append(Entities.escape(text))
                        .append("</li>");
            }
        }

        list.append("</ul>");

        return list.length() > "<ul></ul>".length() ? list.toString() : null;
    }
}
