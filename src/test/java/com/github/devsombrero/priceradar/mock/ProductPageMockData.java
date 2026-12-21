package com.github.devsombrero.priceradar.mock;

import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;

import java.math.BigDecimal;

public final class ProductPageMockData {

    public static final String PAGE_URL = "https://www.loja.com.br/produto/notebook-gamer";
    public static final String SCRAPED_NAME = "Notebook Gamer Pro 16GB";
    public static final String SCRAPED_DESCRIPTION = "Notebook com RTX e 16GB RAM";
    public static final String SCRAPED_IMAGE_URL = "https://cdn.loja.com.br/notebook.jpg";
    public static final BigDecimal SCRAPED_PRICE = new BigDecimal("4299.90");
    public static final String SCRAPED_CURRENCY = "BRL";

    public static final String JSON_LD_PAGE = """
            <html><head>
              <script type="application/ld+json">
              {
                "@context": "https://schema.org",
                "@type": "Product",
                "name": "Notebook Gamer Pro 16GB",
                "description": "Notebook com RTX e 16GB RAM",
                "image": ["https://cdn.loja.com.br/notebook.jpg"],
                "offers": {
                  "@type": "Offer",
                  "price": "4299.90",
                  "priceCurrency": "BRL",
                  "availability": "https://schema.org/InStock"
                }
              }
              </script>
            </head><body><h1>Notebook</h1></body></html>
            """;

    public static final String JSON_LD_GRAPH_PAGE = """
            <html><head>
              <script type="application/ld+json">
              {
                "@context": "https://schema.org",
                "@graph": [
                  {"@type": "BreadcrumbList", "itemListElement": []},
                  {
                    "@type": ["Product", "Thing"],
                    "name": "Smart TV 55",
                    "image": {"@type": "ImageObject", "url": "/img/tv.png"},
                    "offers": [
                      {"@type": "Offer", "price": 0},
                      {"@type": "AggregateOffer", "lowPrice": 2499, "priceCurrency": "brl"}
                    ]
                  }
                ]
              }
              </script>
            </head><body></body></html>
            """;

    public static final String META_TAGS_PAGE = """
            <html><head>
              <meta property="og:title" content="Fone Bluetooth X">
              <meta property="og:description" content="Fone sem fio">
              <meta property="og:image" content="/imagens/fone.png">
              <meta property="product:price:amount" content="199,90">
              <meta property="product:price:currency" content="BRL">
            </head><body></body></html>
            """;

    public static final String MICRODATA_PAGE = """
            <html><body>
              <div itemscope itemtype="https://schema.org/Product">
                <h1 itemprop="name">Cadeira Gamer</h1>
                <img itemprop="image" src="https://cdn.loja.com/cadeira.png">
                <span itemprop="price" content="1.099,00">R$ 1.099,00</span>
                <meta itemprop="priceCurrency" content="BRL">
              </div>
            </body></html>
            """;

    public static final String NO_PRODUCT_DATA_PAGE = """
            <html><head><title>Loja</title></head><body><p>Bem-vindo</p></body></html>
            """;

    private ProductPageMockData() {
    }

    public static ScrapedProduct scrapedProduct() {
        return new ScrapedProduct(
                SCRAPED_NAME,
                SCRAPED_DESCRIPTION,
                SCRAPED_IMAGE_URL,
                SCRAPED_PRICE,
                SCRAPED_CURRENCY
        );
    }

    public static ScrapedProduct scrapedProductWithoutPrice() {
        return new ScrapedProduct(
                SCRAPED_NAME,
                SCRAPED_DESCRIPTION,
                SCRAPED_IMAGE_URL,
                null,
                null
        );
    }
}
