package com.github.devsombrero.priceradar.adapter.out.ecommerce;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.AmazonStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.KabumStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.MercadoLivreStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.PontoStore;
import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.WazStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

class EcommerceStoreRegistryTest {

    private static final String KABUM_PRODUCT = "https://www.kabum.com.br/produto/644868/monitor";
    private static final String KABUM_CATEGORY = "https://www.kabum.com.br/computadores/monitores";
    private static final String AMAZON_PRODUCT = "https://www.amazon.com.br/Monitor/dp/B0DF2WSGF6";

    private final List<EcommerceStore> allStores =
            List.of(new KabumStore(), new AmazonStore(), new PontoStore());

    @Test
    void shouldEnableAllStoresWhenConfigIsEmpty() {
        EcommerceStoreRegistry registry = new EcommerceStoreRegistry(allStores, "", true);

        assertThat(registry.stores()).extracting(EcommerceStore::id)
                .containsExactly("kabum", "amazon", "ponto");
    }

    @Test
    void shouldEnableOnlyConfiguredStores() {
        EcommerceStoreRegistry registry =
                new EcommerceStoreRegistry(allStores, " KABUM , ponto ,", true);

        assertThat(registry.stores()).extracting(EcommerceStore::id)
                .containsExactly("kabum", "ponto");
        assertThat(registry.findByUrl(AMAZON_PRODUCT)).isEmpty();
    }

    @Test
    void shouldFindStoreByUrl() {
        EcommerceStoreRegistry registry = new EcommerceStoreRegistry(allStores, "", true);

        assertThat(registry.findByUrl(KABUM_CATEGORY)).map(EcommerceStore::id).contains("kabum");
        assertThat(registry.findByUrl("https://www.ponto.com.br/x/p/1")).map(EcommerceStore::id).contains("ponto");
        assertThat(registry.findByUrl("https://www.loja-desconhecida.com/p/1")).isEmpty();
    }

    @Test
    void shouldFindStoreOnlyForProductPages() {
        EcommerceStoreRegistry registry = new EcommerceStoreRegistry(allStores, "", true);

        assertThat(registry.findProductStore(KABUM_PRODUCT)).map(EcommerceStore::id).contains("kabum");
        assertThat(registry.findProductStore(AMAZON_PRODUCT)).map(EcommerceStore::id).contains("amazon");
        assertThat(registry.findProductStore(KABUM_CATEGORY)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "https://loja .com/p", "not a url"})
    void shouldReturnEmptyForInvalidUrls(String url) {
        EcommerceStoreRegistry registry = new EcommerceStoreRegistry(allStores, "", true);

        assertThat(registry.findByUrl(url)).isEmpty();
        assertThat(registry.findProductStore(url)).isEmpty();
    }

    @Test
    void shouldRestrictQueryToStoreDomains() {
        EcommerceStoreRegistry registry = new EcommerceStoreRegistry(allStores, "", true);

        assertThat(registry.restrictQuery("monitor gamer")).isEqualTo(
                "monitor gamer site:kabum.com.br/produto OR site:amazon.com.br/dp"
                        + " OR site:pontofrio.com.br OR site:ponto.com.br");
    }

    @Test
    void shouldKeepQueryWhenSiteFilterIsDisabled() {
        EcommerceStoreRegistry registry = new EcommerceStoreRegistry(allStores, "", false);

        assertThat(registry.restrictQuery("monitor gamer")).isEqualTo("monitor gamer");
    }

    @Test
    void shouldKeepQueryWhenNoStoreIsEnabled() {
        EcommerceStoreRegistry registry =
                new EcommerceStoreRegistry(allStores, "inexistente", true);

        assertThat(registry.stores()).isEmpty();
        assertThat(registry.restrictQuery("tv")).isEqualTo("tv");
    }

    @Test
    void shouldLeaveBlockedStoresOutOfSearchFilterByDefault() {
        List<EcommerceStore> stores = List.of(new KabumStore(), new MercadoLivreStore());
        EcommerceStoreRegistry registry = new EcommerceStoreRegistry(stores, "", true);

        assertThat(registry.searchableStores()).extracting(EcommerceStore::id)
                .containsExactly("kabum");
        assertThat(registry.restrictQuery("tv")).isEqualTo("tv site:kabum.com.br/produto");
    }

    @Test
    void shouldStillRecognizeProductsOfBlockedStores() {
        List<EcommerceStore> stores = List.of(new KabumStore(), new MercadoLivreStore());
        EcommerceStoreRegistry registry = new EcommerceStoreRegistry(stores, "", true);

        assertThat(registry.findProductStore("https://www.mercadolivre.com.br/tv/p/MLB123"))
                .map(EcommerceStore::id).contains("mercadolivre");
    }

    @Test
    void shouldSearchBlockedStoresWhenConfigured() {
        List<EcommerceStore> stores = List.of(new KabumStore(), new MercadoLivreStore());
        EcommerceStoreRegistry registry = new EcommerceStoreRegistry(stores, "", true, true);

        assertThat(registry.restrictQuery("tv"))
                .isEqualTo("tv site:kabum.com.br/produto OR site:mercadolivre.com.br");
    }

    @Test
    void shouldKeepQueryWhenOnlyBlockedStoresAreEnabled() {
        EcommerceStoreRegistry registry = new EcommerceStoreRegistry(
                List.of(new MercadoLivreStore()), "", true);

        assertThat(registry.restrictQuery("tv")).isEqualTo("tv");
    }

    @Test
    void shouldFindListingStoreOnlyForStoresWithListingSupport() {
        EcommerceStoreRegistry registry = new EcommerceStoreRegistry(allStores, "", true);

        assertThat(registry.findListingStore(KABUM_CATEGORY))
                .map(EcommerceStore::id).contains("kabum");
        assertThat(registry.findListingStore(KABUM_PRODUCT)).isEmpty();
        assertThat(registry.findListingStore(AMAZON_PRODUCT)).isEmpty();
        assertThat(registry.findListingStore("nao e url")).isEmpty();
        assertThat(registry.findListingStore(null)).isEmpty();
    }

    @Test
    void shouldBuildStoreSearchPages() {
        EcommerceStoreRegistry registry = new EcommerceStoreRegistry(allStores, "", true);

        assertThat(registry.storeSearchPages("Monitor Gamer 27\""))
                .containsOnlyKeys("https://www.kabum.com.br/busca/monitor-gamer-27");
    }

    @Test
    void shouldBuildOneQueryPerSearchableStoreWithoutSearchPage() {
        EcommerceStoreRegistry registry = new EcommerceStoreRegistry(
                List.of(new KabumStore(), new AmazonStore(), new PontoStore(), new MercadoLivreStore(), new WazStore()),
                "", true);

        assertThat(registry.perStoreQueries("monitor")).containsExactly(
                entry("amazon", "monitor site:amazon.com.br/dp"),
                entry("ponto", "monitor site:pontofrio.com.br OR site:ponto.com.br"));
    }
}
