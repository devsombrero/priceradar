package com.github.devsombrero.priceradar.adapter.out.scraping.listing;

import com.github.devsombrero.priceradar.adapter.out.scraping.model.ListedProduct;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class KabumListingExtractorTest {

    private static final Instant NOW = Instant.parse("2026-12-20T12:00:00Z");
    private static final long SALE_START = NOW.minusSeconds(3600).getEpochSecond();
    private static final long SALE_END = NOW.plusSeconds(3600).getEpochSecond();

    private final KabumListingExtractor extractor =
            new KabumListingExtractor(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void shouldIdentifyKabum() {
        assertThat(extractor.storeId()).isEqualTo("kabum");
    }

    @Test
    void shouldExtractProductsFromNextData() {
        List<ListedProduct> products = extractor.extract(page("""
                [
                  {"code": 1017203, "name": "Monitor Gamer ASUS 27", "friendlyName": "monitor-gamer-asus-27",
                   "description": "<p>Painel IPS</p>", "price": 1888.88, "priceWithDiscount": 1699.99,
                   "available": true,
                   "image": "https://images.kabum.com.br/produtos/fotos/1017203/a.jpg"},
                  {"code": "1017202", "name": "Monitor LG 24", "friendlyName": "monitor-lg-24",
                   "tagDescription": "Monitor LG Full HD", "price": 799.90, "priceWithDiscount": 0,
                   "thumbnail": "https://images.kabum.com.br/produtos/fotos/1017202/b.jpg"}
                ]
                """));

        assertThat(products).containsExactly(
                new ListedProduct(
                        "https://www.kabum.com.br/produto/1017203/monitor-gamer-asus-27",
                        "Monitor Gamer ASUS 27",
                        "<p>Painel IPS</p>",
                        "https://images.kabum.com.br/produtos/fotos/1017203/a.jpg",
                        new BigDecimal("1699.99"),
                        "BRL"),
                new ListedProduct(
                        "https://www.kabum.com.br/produto/1017202/monitor-lg-24",
                        "Monitor LG 24",
                        "Monitor LG Full HD",
                        "https://images.kabum.com.br/produtos/fotos/1017202/b.jpg",
                        new BigDecimal("799.9"),
                        "BRL")
        );
    }

    @Test
    void shouldUseFlashSalePriceOnlyWhileActive() {
        List<ListedProduct> products = extractor.extract(page("""
                [
                  {"code": 1, "name": "Ativa", "friendlyName": "ativa", "price": 1500, "priceWithDiscount": 1400,
                   "offer": {"startsAt": %d, "endsAt": %d, "price": 1300, "priceWithDiscount": 1199.90}},
                  {"code": 2, "name": "Encerrada", "friendlyName": "encerrada", "price": 1500, "priceWithDiscount": 1400,
                   "offer": {"startsAt": 0, "endsAt": %d, "price": 900, "priceWithDiscount": 899}}
                ]
                """.formatted(SALE_START, SALE_END, SALE_START)));

        assertThat(products).extracting(ListedProduct::price)
                .containsExactly(new BigDecimal("1199.9"), new BigDecimal("1400"));
    }

    @Test
    void shouldSkipUnavailableAndPricelessProductsAndDuplicates() {
        List<ListedProduct> products = extractor.extract(page("""
                [
                  {"code": 1, "name": "Sem estoque", "friendlyName": "sem-estoque", "price": 10, "available": false},
                  {"code": 2, "name": "Sem preco", "friendlyName": "sem-preco", "price": 0},
                  {"code": 3, "name": "Ok", "friendlyName": "ok", "price": 10},
                  {"code": 3, "name": "Ok", "friendlyName": "ok", "price": 10}
                ]
                """));

        assertThat(products).extracting(ListedProduct::name).containsExactly("Ok");
    }

    @Test
    void shouldIgnoreNonHttpsImages() {
        List<ListedProduct> products = extractor.extract(page("""
                [{"code": 1, "name": "Ok", "friendlyName": "ok", "price": 10, "image": "javascript:alert(1)"}]
                """));

        assertThat(products).singleElement()
                .extracting(ListedProduct::imageUrl).isNull();
    }

    @Test
    void shouldReturnEmptyWithoutNextDataOrWithInvalidJson() {
        assertThat(extractor.extract(Jsoup.parse("<html><body>sem dados</body></html>"))).isEmpty();
        assertThat(extractor.extract(Jsoup.parse(
                "<script id=\"__NEXT_DATA__\" type=\"application/json\">{invalido</script>"))).isEmpty();
    }

    private static Document page(String products) {
        String json = """
                {"props": {"pageProps": {"data": {"catalogServer": {"data": %s}}}}}
                """.formatted(products);
        return Jsoup.parse("<html><body><script id=\"__NEXT_DATA__\" type=\"application/json\">"
                + json + "</script></body></html>");
    }
}
