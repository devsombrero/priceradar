package com.github.devsombrero.priceradar.adapter.out.scraping.parser.source;

import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import org.jsoup.nodes.Document;

/**
 * One way of finding product data in a page. Fields that the source
 * does not find are null; it never returns null itself.
 */
public interface PageDataSource {

    ScrapedProduct read(Document document);
}
