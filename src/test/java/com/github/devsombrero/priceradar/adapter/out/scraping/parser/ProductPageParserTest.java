package com.github.devsombrero.priceradar.adapter.out.scraping.parser;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.AmazonStore;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static com.github.devsombrero.priceradar.mock.ProductPageMockData.JSON_LD_GRAPH_PAGE;
import static com.github.devsombrero.priceradar.mock.ProductPageMockData.JSON_LD_PAGE;
import static com.github.devsombrero.priceradar.mock.ProductPageMockData.META_TAGS_PAGE;
import static com.github.devsombrero.priceradar.mock.ProductPageMockData.MICRODATA_PAGE;
import static com.github.devsombrero.priceradar.mock.ProductPageMockData.NO_PRODUCT_DATA_PAGE;
import static com.github.devsombrero.priceradar.mock.ProductPageMockData.PAGE_URL;
import static com.github.devsombrero.priceradar.mock.ProductPageMockData.SCRAPED_CURRENCY;
import static com.github.devsombrero.priceradar.mock.ProductPageMockData.SCRAPED_DESCRIPTION;
import static com.github.devsombrero.priceradar.mock.ProductPageMockData.SCRAPED_IMAGE_URL;
import static com.github.devsombrero.priceradar.mock.ProductPageMockData.SCRAPED_NAME;
import static org.assertj.core.api.Assertions.assertThat;

class ProductPageParserTest {

    private final ProductPageParser parser =
            new ProductPageParser(new PriceNormalizer());

    @Test
    void shouldParseJsonLdProduct() {
        ScrapedProduct product = parse(JSON_LD_PAGE);

        assertThat(product.name()).isEqualTo(SCRAPED_NAME);
        assertThat(product.description()).isEqualTo(SCRAPED_DESCRIPTION);
        assertThat(product.imageUrl()).isEqualTo(SCRAPED_IMAGE_URL);
        assertThat(product.price()).isEqualByComparingTo("4299.90");
        assertThat(product.currency()).isEqualTo(SCRAPED_CURRENCY);
    }

    @Test
    void shouldFindProductInsideGraphAndUseFirstPositiveOffer() {
        ScrapedProduct product = parse(JSON_LD_GRAPH_PAGE);

        assertThat(product.name()).isEqualTo("Smart TV 55");
        assertThat(product.price()).isEqualByComparingTo("2499");
        assertThat(product.currency()).isEqualTo("BRL");
        assertThat(product.imageUrl())
                .isEqualTo("https://www.loja.com.br/img/tv.png");
    }

    @Test
    void shouldReadPriceSpecification() {
        String html = jsonLdPage("""
                {"@type": "Product", "name": "Mouse",
                 "offers": {"@type": "Offer",
                   "priceSpecification": {"price": "149.90", "priceCurrency": "BRL"}}}
                """);

        ScrapedProduct product = parse(html);

        assertThat(product.price()).isEqualByComparingTo("149.90");
        assertThat(product.currency()).isEqualTo("BRL");
    }

    @Test
    void shouldReadNumericJsonLdPrice() {
        String html = jsonLdPage("""
                {"@type": "Product", "name": "Teclado",
                 "offers": {"price": 349.5, "priceCurrency": "BRL"}}
                """);

        assertThat(parse(html).price())
                .isEqualByComparingTo("349.5");
    }

    @Test
    void shouldSkipMalformedJsonLdAndUseNextScript() {
        String html = """
                <html><head>
                <script type="application/ld+json">{ broken json </script>
                <script type="application/ld+json">
                  {"@type": "Product", "name": "Monitor", "offers": {"price": "999.00"}}
                </script>
                </head></html>
                """;

        ScrapedProduct product = parse(html);

        assertThat(product.name()).isEqualTo("Monitor");
        assertThat(product.price()).isEqualByComparingTo("999.00");
    }

    @Test
    void shouldParseMetaTagsAndResolveRelativeImage() {
        ScrapedProduct product = parse(META_TAGS_PAGE);

        assertThat(product.name()).isEqualTo("Fone Bluetooth X");
        assertThat(product.description()).isEqualTo("Fone sem fio");
        assertThat(product.imageUrl())
                .isEqualTo("https://www.loja.com.br/imagens/fone.png");
        assertThat(product.price()).isEqualByComparingTo("199.90");
        assertThat(product.currency()).isEqualTo("BRL");
    }

    @Test
    void shouldParseMicrodata() {
        ScrapedProduct product = parse(MICRODATA_PAGE);

        assertThat(product.name()).isEqualTo("Cadeira Gamer");
        assertThat(product.imageUrl()).isEqualTo("https://cdn.loja.com/cadeira.png");
        assertThat(product.price()).isEqualByComparingTo("1099.00");
        assertThat(product.currency()).isEqualTo("BRL");
    }

    @Test
    void shouldPreferJsonLdAndFillMissingFieldsFromMetaTags() {
        String html = """
                <html><head>
                <meta property="og:image" content="https://cdn.loja.com/og.png">
                <meta property="og:description" content="Descricao OG">
                <meta property="product:price:amount" content="10.00">
                <script type="application/ld+json">
                  {"@type": "Product", "name": "Nome JSON-LD",
                   "offers": {"price": "20.00", "priceCurrency": "USD"}}
                </script>
                </head></html>
                """;

        ScrapedProduct product = parse(html);

        assertThat(product.name()).isEqualTo("Nome JSON-LD");
        assertThat(product.description()).isEqualTo("Descricao OG");
        assertThat(product.imageUrl()).isEqualTo("https://cdn.loja.com/og.png");
        assertThat(product.price()).isEqualByComparingTo("20.00");
        assertThat(product.currency()).isEqualTo("USD");
    }

    @Test
    void shouldUseMetaPriceWhenJsonLdHasNoPrice() {
        String html = """
                <html><head>
                <meta property="product:price:amount" content="59.90">
                <meta property="product:price:currency" content="BRL">
                <script type="application/ld+json">
                  {"@type": "Product", "name": "Livro"}
                </script>
                </head></html>
                """;

        ScrapedProduct product = parse(html);

        assertThat(product.name()).isEqualTo("Livro");
        assertThat(product.price()).isEqualByComparingTo("59.90");
        assertThat(product.currency()).isEqualTo("BRL");
    }

    @Test
    void shouldIgnoreInvalidCurrencyCode() {
        String html = jsonLdPage("""
                {"@type": "Product", "name": "Item",
                 "offers": {"price": "10.00", "priceCurrency": "R$"}}
                """);

        assertThat(parse(html).currency()).isNull();
    }

    @Test
    void shouldIgnoreNonHttpImageUrls() {
        String html = jsonLdPage("""
                {"@type": "Product", "name": "Item",
                 "image": "javascript:alert(1)",
                 "offers": {"price": "10.00"}}
                """);

        assertThat(parse(html).imageUrl()).isNull();
    }

    @Test
    void shouldIgnoreNonProductJsonLd() {
        String html = jsonLdPage("""
                {"@type": "Organization", "name": "Loja", "offers": {"price": "10.00"}}
                """);

        assertThat(parser.parse(document(html))).isEmpty();
    }

    @Test
    void shouldReturnEmptyWhenPageHasNoProductData() {
        assertThat(parser.parse(document(NO_PRODUCT_DATA_PAGE))).isEmpty();
    }

    @Test
    void shouldReturnProductWithoutPriceWhenOnlyNameIsAvailable() {
        String html = jsonLdPage("""
                {"@type": "Product", "name": "Sem preco"}
                """);

        ScrapedProduct product = parse(html);

        assertThat(product.name()).isEqualTo("Sem preco");
        assertThat(product.hasValidPrice()).isFalse();
    }

    @Test
    void shouldIgnoreZeroPrice() {
        String html = jsonLdPage("""
                {"@type": "Product", "name": "Gratis", "offers": {"price": "0.00"}}
                """);

        assertThat(parse(html).price()).isNull();
    }

    @Test
    void shouldAcceptSchemaOrgTypeAsFullUrl() {
        String html = jsonLdPage("""
                {"@type": "https://schema.org/Product", "name": "Tablet",
                 "offers": {"price": "1500"}}
                """);

        assertThat(parse(html).price())
                .isEqualByComparingTo(new BigDecimal("1500"));
    }

    private ScrapedProduct parse(String html) {
        return parser.parse(document(html)).orElseThrow();
    }

    private static Document document(String html) {
        return Jsoup.parse(html, PAGE_URL);
    }

    private static String jsonLdPage(String json) {
        return "<html><head><script type=\"application/ld+json\">"
                + json
                + "</script></head><body></body></html>";
    }

    @Test
    void shouldPreferStoreSelectorsOverGenericMetaTags() {
        String html = """
                <html><head>
                <meta property="og:title" content="Amazon">
                <meta property="og:image" content="https://m.media-amazon.com/share-icon.png">
                <script type="application/ld+json">
                  {"@type": "Product", "name": "Monitor", "offers": {"price": "662.11", "priceCurrency": "BRL"}}
                </script>
                </head><body>
                <span id="productTitle">  Monitor PC Gamer LG 24 IPS 100Hz  </span>
                <div id="corePrice_feature_div">
                  <span class="a-price a-text-price"><span class="a-offscreen">R$ 899,00</span></span>
                  <span class="a-price"><span class="a-offscreen">R$ 649,90</span></span>
                </div>
                <img id="landingImage" src="data:image/gif;base64,AAA"
                     data-old-hires="https://m.media-amazon.com/images/I/monitor.jpg">
                <div id="feature-bullets"><ul>
                  <li><span>Tela IPS de 24 polegadas</span></li>
                  <li><span>Taxa de 100Hz</span></li>
                </ul></div>
                </body></html>
                """;

        ScrapedProduct product = parser
                .parse(document(html), new AmazonStore().selectors())
                .orElseThrow();

        assertThat(product.name()).isEqualTo("Monitor PC Gamer LG 24 IPS 100Hz");
        assertThat(product.price()).isEqualByComparingTo("649.90");
        assertThat(product.currency()).isEqualTo("BRL");
        assertThat(product.imageUrl()).isEqualTo("https://m.media-amazon.com/images/I/monitor.jpg");
        assertThat(product.description())
                .isEqualTo("<ul><li>Tela IPS de 24 polegadas</li><li>Taxa de 100Hz</li></ul>");
    }

    @Test
    void shouldFallBackToJsonLdWhenStoreSelectorsFindNothing() {
        ScrapedProduct product = parser
                .parse(document(JSON_LD_PAGE), new AmazonStore().selectors())
                .orElseThrow();

        assertThat(product.name()).isEqualTo(SCRAPED_NAME);
        assertThat(product.price()).isEqualByComparingTo("4299.90");
        assertThat(product.currency()).isEqualTo(SCRAPED_CURRENCY);
    }

    @Test
    void shouldReadSelectorContentAttributeAndKeepSingleDescriptionHtml() {
        String html = """
                <html><body>
                <meta itemprop="price" content="1299.90">
                <div class="desc"><p>Linha 1</p><p>Linha 2</p></div>
                </body></html>
                """;
        StoreSelectors selectors = new StoreSelectors(
                List.of(), List.of("meta[itemprop=price]"), List.of(), List.of(".desc"));

        ScrapedProduct product = parser.parse(document(html), selectors).orElseThrow();

        assertThat(product.price()).isEqualByComparingTo("1299.90");
        assertThat(product.description())
                .contains("<p>Linha 1</p>")
                .contains("<p>Linha 2</p>");
    }

    @Test
    void shouldIgnoreInvalidSelectors() {
        StoreSelectors broken = new StoreSelectors(
                List.of("[[invalid"), List.of(":::"), List.of("img["), List.of("<<"));

        ScrapedProduct product = parser.parse(document(JSON_LD_PAGE), broken).orElseThrow();

        assertThat(product.name()).isEqualTo(SCRAPED_NAME);
    }

    @Test
    void shouldDecodeHtmlEntitiesInJsonLdText() {
        String html = jsonLdPage("""
                {"@type": "Product", "name": "Monitor LG 24&rdquo; IPS",
                 "description": "Frete GR&Aacute;TIS e &oacute;timos pre&ccedil;os",
                 "offers": {"price": "662.11"}}
                """);

        ScrapedProduct product = parse(html);

        assertThat(product.name()).isEqualTo("Monitor LG 24” IPS");
        assertThat(product.description()).isEqualTo("Frete GRÁTIS e ótimos preços");
    }
}
