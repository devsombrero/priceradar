package com.github.devsombrero.priceradar.configuration;

import com.github.devsombrero.priceradar.application.port.in.GetProductDetailsInputPort;
import com.github.devsombrero.priceradar.application.port.in.SearchProductsInputPort;
import com.github.devsombrero.priceradar.application.port.out.ProductPersistenceOutputPort;
import com.github.devsombrero.priceradar.application.port.out.SearchProviderOutputPort;
import com.github.devsombrero.priceradar.application.port.out.SearchResultCacheOutputPort;
import com.github.devsombrero.priceradar.application.usecase.GetProductDetailsUseCase;
import com.github.devsombrero.priceradar.application.usecase.SearchProductsUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCaseConfiguration {

    @Bean
    public SearchProductsInputPort searchProductsUseCase(
            SearchProviderOutputPort searchProviderOutputPort,
            SearchResultCacheOutputPort searchResultCacheOutputPort,
            ProductPersistenceOutputPort productPersistenceOutputPort,
            @Value("${priceradar.search.max-offers:100}") int maxOffers
    ) {
        return new SearchProductsUseCase(
                searchProviderOutputPort,
                searchResultCacheOutputPort,
                productPersistenceOutputPort,
                maxOffers
        );
    }

    @Bean
    public GetProductDetailsInputPort getProductDetailsUseCase(
            SearchResultCacheOutputPort searchResultCacheOutputPort,
            ProductPersistenceOutputPort productPersistenceOutputPort
    ) {
        return new GetProductDetailsUseCase(searchResultCacheOutputPort, productPersistenceOutputPort);
    }
}
