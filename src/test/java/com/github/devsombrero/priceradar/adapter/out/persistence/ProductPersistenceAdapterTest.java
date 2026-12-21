package com.github.devsombrero.priceradar.adapter.out.persistence;

import com.github.devsombrero.priceradar.TestcontainersConfiguration;
import com.github.devsombrero.priceradar.adapter.out.persistence.entity.PriceHistoryEntity;
import com.github.devsombrero.priceradar.adapter.out.persistence.mapper.ProductPersistenceMapper;
import com.github.devsombrero.priceradar.adapter.out.persistence.repository.OfferJpaRepository;
import com.github.devsombrero.priceradar.adapter.out.persistence.repository.PriceHistoryJpaRepository;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static com.github.devsombrero.priceradar.mock.ProductMockData.searchResult;
import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        TestcontainersConfiguration.class,
        ProductPersistenceAdapter.class,
        ProductPersistenceMapper.class
})
class ProductPersistenceAdapterTest {

    private static final String LONG_URL =
            "https://www.kabum.com.br/produto/1017203/" + "monitor-gamer-asus-tuf-27-qhd-255hz-".repeat(10);

    @Autowired
    private ProductPersistenceAdapter adapter;

    @Autowired
    private OfferJpaRepository offerRepository;

    @Autowired
    private PriceHistoryJpaRepository priceHistoryRepository;

    @Test
    void shouldStoreNewProductOfferAndFirstPrice() {
        ProductSearchResult found = searchResult("KaBuM!", LONG_URL);

        ProductSearchResult stored = adapter.saveAll(List.of(found)).getFirst();

        assertThat(stored.product().getId()).isEqualTo(found.product().getId());
        assertThat(stored.offer().getId()).isEqualTo(found.offer().getId());
        assertThat(stored.offer().getProductUrl()).isEqualTo(LONG_URL);
        assertThat(stored.offer().getCurrentPrice()).isEqualByComparingTo("2999.90");
        assertThat(prices(stored.offer().getId())).containsExactly(new BigDecimal("2999.90"));
    }

    @Test
    void shouldKeepIdsOfAKnownPageAndRefreshItsData() {
        ProductSearchResult first = adapter.saveAll(
                List.of(searchResult("KaBuM!", "https://www.kabum.com.br/produto/1/monitor"))).getFirst();

        ProductSearchResult again = searchResult("KaBuM!", "https://kabum.com.br/produto/1/monitor/?ref=busca");
        again.product().setName("Monitor 27 atualizado");

        ProductSearchResult stored = adapter.saveAll(List.of(again)).getFirst();

        assertThat(stored.product().getId()).isEqualTo(first.product().getId());
        assertThat(stored.offer().getId()).isEqualTo(first.offer().getId());
        assertThat(stored.product().getName()).isEqualTo("Monitor 27 atualizado");
        assertThat(stored.offer().getProductUrl()).isEqualTo("https://kabum.com.br/produto/1/monitor/?ref=busca");
        assertThat(offerRepository.count()).isEqualTo(1);
    }

    @Test
    void shouldRecordPriceHistoryOnlyWhenPriceChanges() {
        String url = "https://www.kabum.com.br/produto/2/monitor";
        UUID offerId = adapter.saveAll(List.of(searchResult("KaBuM!", url))).getFirst().offer().getId();

        adapter.saveAll(List.of(searchResult("KaBuM!", url)));

        ProductSearchResult cheaper = searchResult("KaBuM!", url);
        cheaper.offer().setCurrentPrice(new BigDecimal("2499.90"));
        ProductSearchResult stored = adapter.saveAll(List.of(cheaper)).getFirst();

        assertThat(stored.offer().getCurrentPrice()).isEqualByComparingTo("2499.90");
        assertThat(prices(offerId)).containsExactly(new BigDecimal("2999.90"), new BigDecimal("2499.90"));
    }

    @Test
    void shouldKeepStoredDescriptionWhenNewDataLacksIt() {
        String url = "https://www.kabum.com.br/produto/3/monitor";
        adapter.saveAll(List.of(searchResult("KaBuM!", url)));

        ProductSearchResult withoutDescription = searchResult("KaBuM!", url);
        withoutDescription.product().setDescription(null);

        ProductSearchResult stored = adapter.saveAll(List.of(withoutDescription)).getFirst();

        assertThat(stored.product().getDescription()).isNotNull();
    }

    @Test
    void shouldStoreOnePagePerCanonicalUrlInTheSameBatch() {
        List<ProductSearchResult> stored = adapter.saveAll(List.of(
                searchResult("KaBuM!", "https://www.kabum.com.br/produto/4/monitor"),
                searchResult("KaBuM!", "https://kabum.com.br/produto/4/monitor/"),
                searchResult("KaBuM!", "https://www.kabum.com.br/produto/5/monitor")));

        assertThat(stored).hasSize(2);
        assertThat(offerRepository.count()).isEqualTo(2);
    }

    @Test
    void shouldFindStoredProductWithItsOffer() {
        ProductSearchResult stored = adapter.saveAll(
                List.of(searchResult("KaBuM!", "https://www.kabum.com.br/produto/6/monitor"))).getFirst();

        assertThat(adapter.findByProductId(stored.product().getId()))
                .hasValueSatisfying(found -> {
                    assertThat(found.product().getName()).isEqualTo(stored.product().getName());
                    assertThat(found.offer().getId()).isEqualTo(stored.offer().getId());
                    assertThat(found.offer().getLastCheckedAt()).isNotNull();
                });
        assertThat(adapter.findByProductId(UUID.randomUUID())).isEmpty();
        assertThat(adapter.findByProductId(null)).isEmpty();
    }

    @Test
    void shouldReturnEmptyForNoResults() {
        assertThat(adapter.saveAll(List.of())).isEmpty();
        assertThat(adapter.saveAll(null)).isEmpty();
    }

    private List<BigDecimal> prices(UUID offerId) {
        return priceHistoryRepository.findAllByOfferIdOrderByRecordedAtAsc(offerId).stream()
                .map(PriceHistoryEntity::getPrice)
                .toList();
    }
}
