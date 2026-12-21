package com.github.devsombrero.priceradar.adapter.out.scraping.listing;

import com.github.devsombrero.priceradar.adapter.out.scraping.model.ListedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.PriceNormalizer;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JsonLdItemListExtractorTest {

    private static final String PAGE_URL = "https://www.waz.com.br/monitor%20gamer?_q=monitor%20gamer&map=ft";

    private final JsonLdItemListExtractor extractor = new JsonLdItemListExtractor(new PriceNormalizer());

    @Test
    void shouldReadProductsFromItemList() {
        List<ListedProduct> products = extractor.extract(page("""
                {"@context": "https://schema.org", "@type": "ItemList", "itemListElement": [
                  {"@type": "ListItem", "position": 1, "item": {
                    "@type": "Product",
                    "@id": "https://www.waz.com.br/monitor-samsung-odyssey-g5/p",
                    "name": "Monitor Gamer 27&quot; Samsung",
                    "description": "Painel VA",
                    "image": "https://waz.vtexassets.com/arquivos/ids/1.jpg",
                    "offers": {"@type": "AggregateOffer", "lowPrice": 1899.9, "highPrice": 1999.9,
                               "priceCurrency": "BRL",
                               "offers": [{"@type": "Offer", "price": 1899.9,
                                           "availability": "http://schema.org/InStock"}]}}},
                  {"@type": "ListItem", "position": 2, "item": {
                    "@type": "Product", "url": "/monitor-lg-24/p", "name": "Monitor LG 24",
                    "offers": {"@type": "Offer", "price": "799,90"}}}
                ]}
                """));

        assertThat(products).containsExactly(
                new ListedProduct(
                        "https://www.waz.com.br/monitor-samsung-odyssey-g5/p",
                        "Monitor Gamer 27\" Samsung",
                        "Painel VA",
                        "https://waz.vtexassets.com/arquivos/ids/1.jpg",
                        new BigDecimal("1899.9"),
                        "BRL"),
                new ListedProduct(
                        "https://www.waz.com.br/monitor-lg-24/p",
                        "Monitor LG 24",
                        null,
                        null,
                        new BigDecimal("799.90"),
                        "BRL")
        );
    }

    @Test
    void shouldSkipOutOfStockAndPricelessProducts() {
        List<ListedProduct> products = extractor.extract(page("""
                {"@type": "ItemList", "itemListElement": [
                  {"item": {"@type": "Product", "@id": "https://www.waz.com.br/esgotado/p", "name": "Esgotado",
                            "offers": {"@type": "AggregateOffer", "lowPrice": 10,
                                       "offers": [{"price": 10, "availability": "http://schema.org/OutOfStock"}]}}},
                  {"item": {"@type": "Product", "@id": "https://www.waz.com.br/sem-preco/p", "name": "Sem preco",
                            "offers": {"@type": "Offer", "price": 0}}},
                  {"item": {"@type": "Product", "@id": "https://www.waz.com.br/ok/p", "name": "Ok",
                            "offers": {"@type": "Offer", "price": 10, "availability": "https://schema.org/InStock"}}}
                ]}
                """));

        assertThat(products).extracting(ListedProduct::name).containsExactly("Ok");
    }

    @Test
    void shouldIgnoreDuplicatesInvalidJsonAndPagesWithoutProducts() {
        String product = """
                {"@type": "Product", "@id": "https://www.waz.com.br/ok/p", "name": "Ok", "offers": {"price": 10}}
                """;
        Document document = Jsoup.parse(
                "<script type=\"application/ld+json\">" + product + "</script>"
                        + "<script type=\"application/ld+json\">" + product + "</script>"
                        + "<script type=\"application/ld+json\">{invalido</script>",
                PAGE_URL);

        assertThat(extractor.extract(document)).hasSize(1);
        assertThat(extractor.extract(Jsoup.parse("<p>sem dados</p>", PAGE_URL))).isEmpty();
    }

    private static Document page(String json) {
        return Jsoup.parse("<html><head><script type=\"application/ld+json\">" + json
                + "</script></head><body></body></html>", PAGE_URL);
    }
}
