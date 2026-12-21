package com.github.devsombrero.priceradar.adapter.out.scraping;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.EcommerceStoreRegistry;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.StoreSelectors;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.KabumStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.MercadoLivreStore;
import com.github.devsombrero.priceradar.adapter.out.scraping.fetcher.HtmlPageFetcher;
import com.github.devsombrero.priceradar.adapter.out.scraping.listing.JsonLdItemListExtractor;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ScrapedProduct;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.PriceNormalizer;
import com.github.devsombrero.priceradar.adapter.out.scraping.parser.ProductPageParser;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static com.github.devsombrero.priceradar.mock.ProductPageMockData.scrapedProduct;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductPageScraperTest {

    private static final String URL_A = "https://a.com/p";
    private static final String URL_B = "https://b.com/p";

    @Mock
    private HtmlPageFetcher htmlPageFetcher;

    @Mock
    private ProductPageParser productPageParser;

    @Test
    void shouldFetchAndParsePage() {
        Document document = Jsoup.parse("<html></html>", URL_A);
        ScrapedProduct product = scrapedProduct();
        when(htmlPageFetcher.fetch(URL_A)).thenReturn(Optional.of(document));
        when(productPageParser.parse(eq(document), any())).thenReturn(Optional.of(product));

        assertThat(scraper(true, 4, 5000).scrape(URL_A)).contains(product);
    }

    @Test
    void shouldReturnEmptyWhenFetchFails() {
        when(htmlPageFetcher.fetch(URL_A)).thenReturn(Optional.empty());

        assertThat(scraper(true, 4, 5000).scrape(URL_A)).isEmpty();
        verify(productPageParser, never()).parse(any(), any());
    }

    @Test
    void shouldSwallowUnexpectedExceptions() {
        when(htmlPageFetcher.fetch(URL_A)).thenThrow(new IllegalStateException("boom"));

        assertThat(scraper(true, 4, 5000).scrape(URL_A)).isEmpty();
    }

    @Test
    void shouldDoNothingWhenDisabled() {
        ProductPageScraper scraper = scraper(false, 4, 5000);

        assertThat(scraper.scrape(URL_A)).isEmpty();
        assertThat(scraper.scrapeAll(List.of(URL_A, URL_B))).isEmpty();
        verify(htmlPageFetcher, never()).fetch(anyString());
    }

    @Test
    void shouldScrapeAllUrlsAndKeepOnlySuccessfulPages() {
        Document document = Jsoup.parse("<html></html>", URL_A);
        ScrapedProduct product = scrapedProduct();
        when(htmlPageFetcher.fetch(URL_A)).thenReturn(Optional.of(document));
        when(htmlPageFetcher.fetch(URL_B)).thenReturn(Optional.empty());
        when(productPageParser.parse(eq(document), any())).thenReturn(Optional.of(product));

        Map<String, ScrapedProduct> scraped =
                scraper(true, 4, 5000).scrapeAll(List.of(URL_A, URL_B));

        assertThat(scraped).containsExactly(Map.entry(URL_A, product));
    }

    @Test
    void shouldScrapeDuplicateUrlsOnlyOnce() {
        when(htmlPageFetcher.fetch(URL_A)).thenReturn(Optional.empty());

        scraper(true, 4, 5000).scrapeAll(List.of(URL_A, URL_A, URL_A));

        verify(htmlPageFetcher, times(1)).fetch(URL_A);
    }

    @Test
    void shouldReturnEmptyMapForNoUrls() {
        assertThat(scraper(true, 4, 5000).scrapeAll(List.of())).isEmpty();
        assertThat(scraper(true, 4, 5000).scrapeAll(null)).isEmpty();
    }

    @Test
    void shouldDropPagesThatExceedTotalTimeout() {
        Document document = Jsoup.parse("<html></html>", URL_A);
        ScrapedProduct product = scrapedProduct();
        when(htmlPageFetcher.fetch(URL_A)).thenReturn(Optional.of(document));
        when(htmlPageFetcher.fetch(URL_B)).thenAnswer(invocation -> {
            Thread.sleep(5_000);
            return Optional.of(document);
        });
        when(productPageParser.parse(eq(document), any())).thenReturn(Optional.of(product));

        long start = System.nanoTime();
        Map<String, ScrapedProduct> scraped =
                scraper(true, 4, 300).scrapeAll(List.of(URL_A, URL_B));
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000;

        assertThat(scraped).containsOnlyKeys(URL_A);
        assertThat(elapsedMillis).isLessThan(3_000);
    }

    @Test
    void shouldRespectMaxConcurrency() {
        AtomicInteger running = new AtomicInteger();
        AtomicInteger peak = new AtomicInteger();
        when(htmlPageFetcher.fetch(anyString())).thenAnswer(invocation -> {
            int now = running.incrementAndGet();
            peak.accumulateAndGet(now, Math::max);
            Thread.sleep(50);
            running.decrementAndGet();
            return Optional.empty();
        });

        List<String> urls = List.of(
                "https://1.com", "https://2.com", "https://3.com",
                "https://4.com", "https://5.com", "https://6.com"
        );

        scraper(true, 2, 5000).scrapeAll(urls);

        assertThat(peak.get()).isLessThanOrEqualTo(2);
        verify(htmlPageFetcher, times(6)).fetch(anyString());
    }

    private ProductPageScraper scraper(boolean enabled, int maxConcurrency, long totalTimeoutMillis) {
        return new ProductPageScraper(
                htmlPageFetcher,
                productPageParser,
                new EcommerceStoreRegistry(
                        List.of(new KabumStore(), new MercadoLivreStore()), "", true),
                List.of(),
                new JsonLdItemListExtractor(new PriceNormalizer()),
                enabled,
                maxConcurrency,
                totalTimeoutMillis
        );
    }

    @Test
    void shouldNotRequestStoresThatBlockAutomatedAccess() {
        String mercadoLivre = "https://www.mercadolivre.com.br/monitor/p/MLB46560669";

        assertThat(scraper(true, 4, 5000).scrape(mercadoLivre)).isEmpty();
        assertThat(scraper(true, 4, 5000).scrapeAll(List.of(mercadoLivre))).isEmpty();
        verify(htmlPageFetcher, never()).fetch(anyString());
    }

    @Test
    void shouldUseStoreSelectorsForKnownStore() {
        String kabum = "https://www.kabum.com.br/produto/644868/monitor";
        Document document = Jsoup.parse("<html></html>", kabum);
        when(htmlPageFetcher.fetch(kabum)).thenReturn(Optional.of(document));
        when(productPageParser.parse(eq(document), any())).thenReturn(Optional.of(scrapedProduct()));

        scraper(true, 4, 5000).scrape(kabum);

        verify(productPageParser).parse(document, new KabumStore().selectors());
    }

    @Test
    void shouldUseNoSelectorsForUnknownStore() {
        Document document = Jsoup.parse("<html></html>", URL_A);
        when(htmlPageFetcher.fetch(URL_A)).thenReturn(Optional.of(document));
        when(productPageParser.parse(eq(document), any())).thenReturn(Optional.empty());

        scraper(true, 4, 5000).scrape(URL_A);

        verify(productPageParser).parse(document, StoreSelectors.NONE);
    }
}
