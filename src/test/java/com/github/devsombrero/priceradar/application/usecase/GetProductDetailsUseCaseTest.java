package com.github.devsombrero.priceradar.application.usecase;

import com.github.devsombrero.priceradar.application.port.out.ProductPersistenceOutputPort;
import com.github.devsombrero.priceradar.application.port.out.SearchResultCacheOutputPort;
import com.github.devsombrero.priceradar.domain.dto.ProductSearchResult;
import com.github.devsombrero.priceradar.domain.exception.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static com.github.devsombrero.priceradar.mock.ProductMockData.searchResult;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetProductDetailsUseCaseTest {

    @Mock
    private SearchResultCacheOutputPort searchResultCacheOutputPort;

    @Mock
    private ProductPersistenceOutputPort productPersistenceOutputPort;

    private GetProductDetailsUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new GetProductDetailsUseCase(searchResultCacheOutputPort, productPersistenceOutputPort);
    }

    @Test
    void shouldReturnCachedProduct() {
        ProductSearchResult result = searchResult();
        UUID productId = result.product().getId();
        when(searchResultCacheOutputPort.findByProductId(productId))
                .thenReturn(Optional.of(result));

        assertThat(useCase.execute(productId)).isSameAs(result);
    }

    @Test
    void shouldThrowWhenProductIsNeitherCachedNorStored() {
        UUID productId = UUID.randomUUID();
        when(searchResultCacheOutputPort.findByProductId(productId))
                .thenReturn(Optional.empty());
        when(productPersistenceOutputPort.findByProductId(productId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(productId))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(productId.toString());
    }

    @Test
    void shouldThrowWhenIdIsNull() {
        assertThatThrownBy(() -> useCase.execute(null))
                .isInstanceOf(EntityNotFoundException.class);

        verifyNoInteractions(searchResultCacheOutputPort, productPersistenceOutputPort);
    }

    @Test
    void shouldLoadStoredProductWhenCacheExpired() {
        ProductSearchResult stored = searchResult();
        UUID productId = stored.product().getId();
        when(searchResultCacheOutputPort.findByProductId(productId))
                .thenReturn(Optional.empty());
        when(productPersistenceOutputPort.findByProductId(productId))
                .thenReturn(Optional.of(stored));

        assertThat(useCase.execute(productId)).isSameAs(stored);
    }

    @Test
    void shouldNotQueryDatabaseWhenProductIsCached() {
        ProductSearchResult result = searchResult();
        UUID productId = result.product().getId();
        when(searchResultCacheOutputPort.findByProductId(productId))
                .thenReturn(Optional.of(result));

        useCase.execute(productId);

        verifyNoInteractions(productPersistenceOutputPort);
    }
}
