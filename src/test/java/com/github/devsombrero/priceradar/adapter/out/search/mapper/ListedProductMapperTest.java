package com.github.devsombrero.priceradar.adapter.out.search.mapper;

import com.github.devsombrero.priceradar.adapter.out.ecommerce.store.KabumStore;
import com.github.devsombrero.priceradar.adapter.out.scraping.model.ListedProduct;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ListedProductMapperTest {

    private final ListedProductMapper mapper = new ListedProductMapper();

    @Test
    void shouldMapListedProductToSearchResult() {
        ListedProduct listed = new ListedProduct(
                "https://www.kabum.com.br/produto/1/monitor", "Monitor 27", "desc",
                "https://images.kabum.com.br/1.jpg", new BigDecimal("999.90"), null);

        ProductSearchResult result = mapper.toProductSearchResult(listed, new KabumStore()).orElseThrow();

        assertThat(result.product().getName()).isEqualTo("Monitor 27");
        assertThat(result.product().getDescription()).isEqualTo("desc");
        assertThat(result.product().getImageUrl()).isEqualTo("https://images.kabum.com.br/1.jpg");
        assertThat(result.offer().getProductId()).isEqualTo(result.product().getId());
        assertThat(result.offer().getStoreName()).isEqualTo("KaBuM!");
        assertThat(result.offer().getProductUrl()).isEqualTo("https://www.kabum.com.br/produto/1/monitor");
        assertThat(result.offer().getCurrentPrice()).isEqualByComparingTo("999.90");
        assertThat(result.offer().getCurrency()).isEqualTo("BRL");
        assertThat(result.offer().getLastCheckedAt()).isNotNull();
    }

    @Test
    void shouldRejectInvalidInput() {
        ListedProduct noPrice = new ListedProduct("https://www.kabum.com.br/produto/1/x", "X", null, null, null, "BRL");

        assertThat(mapper.toProductSearchResult(noPrice, new KabumStore())).isEmpty();
        assertThat(mapper.toProductSearchResult(null, new KabumStore())).isEmpty();
    }
}
