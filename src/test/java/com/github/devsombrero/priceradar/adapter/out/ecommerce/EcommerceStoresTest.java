package com.github.devsombrero.priceradar.adapter.out.ecommerce;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.AmazonStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.AmericanasStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.CarrefourStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.CasasBahiaStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.FastShopStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.IbyteStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.KabumStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.MagaluStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.MercadoLivreStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.PichauStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.PontoStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.TerabyteStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.WazStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class EcommerceStoresTest {

    private static final Map<String, EcommerceStore> STORES = Stream.of(
                    new MercadoLivreStore(), new KabumStore(), new MagaluStore(),
                    new AmazonStore(), new TerabyteStore(), new PichauStore(),
                    new CasasBahiaStore(), new PontoStore(), new AmericanasStore(),
                    new CarrefourStore(), new FastShopStore())
            .collect(Collectors.toMap(EcommerceStore::id, Function.identity()));

    @Test
    void shouldHaveElevenStoresWithUniqueIds() {
        assertThat(STORES).hasSize(11);
    }

    static Stream<Arguments> productUrls() {
        return Stream.of(
                Arguments.of("mercadolivre", "https://www.mercadolivre.com.br/monitor-gamer-samsung-24-fhd100-hz-hdmi-vgapreto-s3/p/MLB46560669"),
                Arguments.of("mercadolivre", "https://produto.mercadolivre.com.br/MLB-1234567890-monitor-gamer-_JM"),
                Arguments.of("kabum", "https://www.kabum.com.br/produto/644868/monitor-gamer-lg-24-full-hd-100hz-ips-5ms-hdmi-ajuste-de-inclinacao-preto-24ms500-b"),
                Arguments.of("magalu", "https://www.magazineluiza.com.br/monitor-gamer-aoc-24-180hz-05ms-ips-24g4-p/p/jaekdf3jdd/in/mlcd/"),
                Arguments.of("amazon", "https://www.amazon.com.br/Monitor-Gamer-LG-24MS500-100Hz/dp/B0DF2WSGF6"),
                Arguments.of("amazon", "https://www.amazon.com.br/gp/product/B0DF2WSGF6?th=1"),
                Arguments.of("terabyte", "https://www.terabyteshop.com.br/produto/31035/monitor-gamer-lg-ultragear-24-pol-full-hd-180hz-ips-1ms-freesyncg-sync-hdmidp-24gs60f-bawzm"),
                Arguments.of("pichau", "https://www.pichau.com.br/monitor-gamer-aoc-agon-g50-24-pol-ips-fhd-0-5ms-144hz-g-sync-hdmi-dp-24g50f"),
                Arguments.of("casasbahia", "https://www.casasbahia.com.br/monitor-gamer-lg-24/p/55012345"),
                Arguments.of("ponto", "https://www.pontofrio.com.br/monitor-gamer-lg-24/p/55012345"),
                Arguments.of("ponto", "https://www.ponto.com.br/monitor-gamer-lg-24/p/55012345"),
                Arguments.of("americanas", "https://www.americanas.com.br/produto/7512345678"),
                Arguments.of("americanas", "https://www.americanas.com.br/monitor-gamer-lg-24/p"),
                Arguments.of("carrefour", "https://www.carrefour.com.br/monitor-gamer-lg-24-mp912345/p"),
                Arguments.of("fastshop", "https://www.fastshop.com.br/web/p/d/LG24MS500_PRD/monitor-lg-24"),
                Arguments.of("fastshop", "https://site.fastshop.com.br/monitor-lg-24-ms500/p")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("productUrls")
    void shouldRecognizeProductUrls(String storeId, String url) {
        assertThat(STORES.get(storeId).isProductUrl(URI.create(url))).isTrue();
    }

    static Stream<Arguments> nonProductUrls() {
        return Stream.of(
                Arguments.of("mercadolivre", "https://lista.mercadolivre.com.br/monitor-24"),
                Arguments.of("kabum", "https://www.kabum.com.br/computadores/monitores"),
                Arguments.of("magalu", "https://www.magazineluiza.com.br/busca/monitor+24+polegadas/"),
                Arguments.of("magalu", "https://www.magazineluiza.com.br/blog-da-lu/c/in/mlcd/monitor-gamer-24-ou-27-polegadas/14594/"),
                Arguments.of("amazon", "https://www.amazon.com.br/monitor-24-polegadas/s?k=monitor+24+polegadas"),
                Arguments.of("terabyte", "https://www.terabyteshop.com.br/monitores"),
                Arguments.of("terabyte", "https://www.terabyteshop.com.br/monitor-24polegadas"),
                Arguments.of("pichau", "https://www.pichau.com.br/monitores/monitores-gamer"),
                Arguments.of("pichau", "https://www.pichau.com.br/monitores"),
                Arguments.of("casasbahia", "https://www.casasbahia.com.br/monitores/b"),
                Arguments.of("carrefour", "https://www.carrefour.com.br/busca/monitor"),
                Arguments.of("kabum", "https://www.pichau.com.br/produto/123")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("nonProductUrls")
    void shouldRejectCategorySearchAndForeignUrls(String storeId, String url) {
        assertThat(STORES.get(storeId).isProductUrl(URI.create(url))).isFalse();
    }

    @Test
    void shouldMatchSubdomainsButNotLookalikeDomains() {
        EcommerceStore kabum = STORES.get("kabum");

        assertThat(kabum.matchesHost("www.kabum.com.br")).isTrue();
        assertThat(kabum.matchesHost("KABUM.COM.BR")).isTrue();
        assertThat(kabum.matchesHost("fakekabum.com.br")).isFalse();
        assertThat(kabum.matchesHost("kabum.com.br.evil.com")).isFalse();
        assertThat(kabum.matchesHost(null)).isFalse();
    }

    static Stream<Arguments> titles() {
        return Stream.of(
                Arguments.of("kabum", "Monitor Gamer LG 24 Full HD | KaBuM!", "Monitor Gamer LG 24 Full HD"),
                Arguments.of("kabum", "Monitor Gamer LG 24 Full HD 100Hz 5Ms IPS  KaBuM", "Monitor Gamer LG 24 Full HD 100Hz 5Ms IPS"),
                Arguments.of("amazon", "Amazon.com.br : Monitor LG 24MS500", "Monitor LG 24MS500"),
                Arguments.of("amazon", "Monitor LG 24MS500 | Amazon.com.br", "Monitor LG 24MS500"),
                Arguments.of("amazon", "Monitor LG 24MS500 : Amazon.com.br: Computadores e Informática", "Monitor LG 24MS500"),
                Arguments.of("mercadolivre", "Monitor Samsung 24 | Frete grátis", "Monitor Samsung 24"),
                Arguments.of("mercadolivre", "Monitor Samsung 24 - Mercado Livre", "Monitor Samsung 24"),
                Arguments.of("magalu", "Monitor AOC 24 - Magazine Luiza", "Monitor AOC 24"),
                Arguments.of("pichau", "Monitor Gamer AOC 24G50F | Pichau", "Monitor Gamer AOC 24G50F"),
                Arguments.of("terabyte", "Monitor Gamer LG 24 - Terabyteshop", "Monitor Gamer LG 24"),
                Arguments.of("ponto", "Monitor LG 24 | Ponto", "Monitor LG 24"),
                Arguments.of("kabum", "KaBuM!", "KaBuM!")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("titles")
    void shouldCleanStoreNoiseFromTitles(String storeId, String raw, String expected) {
        assertThat(STORES.get(storeId).cleanTitle(raw)).isEqualTo(expected);
    }

    @Test
    void shouldBuildSiteFilterForEveryDomain() {
        assertThat(STORES.get("ponto").siteFilter())
                .isEqualTo("site:pontofrio.com.br OR site:ponto.com.br");
        assertThat(STORES.get("kabum").siteFilter()).isEqualTo("site:kabum.com.br/produto");
        assertThat(STORES.get("amazon").siteFilter()).isEqualTo("site:amazon.com.br/dp");
        assertThat(STORES.get("terabyte").siteFilter()).isEqualTo("site:terabyteshop.com.br/produto");
        assertThat(STORES.get("magalu").siteFilter()).isEqualTo("site:magazineluiza.com.br");
    }

    @Test
    void shouldNotScrapeStoresThatBlockAutomatedAccess() {
        List<String> blocked = STORES.values().stream()
                .filter(store -> !store.pageScrapingAllowed())
                .map(EcommerceStore::id)
                .sorted()
                .toList();

        assertThat(blocked).containsExactly("magalu", "mercadolivre", "pichau", "terabyte");
    }

    @Test
    void shouldExposeSelectorsForVerifiedStores() {
        assertThat(STORES.get("amazon").selectors().name()).contains("#productTitle");
        assertThat(STORES.get("kabum").selectors().price()).isNotEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://www.kabum.com.br/computadores/monitores/monitor-gamer",
            "https://www.kabum.com.br/hardware/placa-de-video-vga",
            "https://www.kabum.com.br/busca/monitor-gamer",
            "https://www.kabum.com.br/computadores/monitores?page_number=2"
    })
    void kabumShouldRecognizeListingPages(String url) {
        assertThat(new KabumStore().isListingUrl(URI.create(url))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://www.kabum.com.br/",
            "https://www.kabum.com.br/produto/644868/monitor",
            "https://www.kabum.com.br/login",
            "https://www.kabum.com.br/hotsite/black-friday",
            "https://www.amazon.com.br/computadores/monitores"
    })
    void kabumShouldRejectNonListingPages(String url) {
        assertThat(new KabumStore().isListingUrl(URI.create(url))).isFalse();
    }

    @Test
    void kabumSearchPageShouldUseSlugWithoutQueryString() {
        assertThat(new KabumStore().searchPageUrl("Placa de Vídeo RTX 4060"))
                .contains("https://www.kabum.com.br/busca/placa-de-video-rtx-4060");
        assertThat(new KabumStore().searchPageUrl("  !!  ")).isEmpty();
    }

    @Test
    void storesWithoutListingSupportShouldNotOfferSearchPages() {
        assertThat(new AmazonStore().searchPageUrl("monitor")).isEmpty();
        assertThat(new AmazonStore().isListingUrl(URI.create("https://www.amazon.com.br/s?k=monitor"))).isFalse();
    }

    @Test
    void vtexStoresShouldBuildLowerCaseFullTextSearchUrl() {
        assertThat(new WazStore().searchPageUrl("  Monitor   Gamer PS5 "))
                .contains("https://www.waz.com.br/monitor%20gamer%20ps5?_q=monitor%20gamer%20ps5&map=ft");
        assertThat(new IbyteStore().searchPageUrl("SSD 1TB"))
                .contains("https://www.ibyte.com.br/ssd%201tb?_q=ssd%201tb&map=ft");
        assertThat(new WazStore().searchPageUrl(" ")).isEmpty();
    }

    @Test
    void vtexStoresShouldRecognizeProductPages() {
        assertThat(new WazStore().isProductUrl(URI.create("https://www.waz.com.br/monitor-samsung-g5/p"))).isTrue();
        assertThat(new IbyteStore().isProductUrl(URI.create("https://www.ibyte.com.br/monitor-ox-27/p"))).isTrue();
        assertThat(new WazStore().isProductUrl(URI.create("https://www.waz.com.br/monitores"))).isFalse();
        assertThat(new WazStore().pageScrapingAllowed()).isTrue();
    }
}
