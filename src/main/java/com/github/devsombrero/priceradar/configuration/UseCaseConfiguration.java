package com.github.devsombrero.priceradar.configuration;

import com.github.devsombrero.priceradar.application.port.in.GetProductDetailsInputPort;
import com.github.devsombrero.priceradar.application.port.in.SearchProductsInputPort;
import com.github.devsombrero.priceradar.application.port.out.SearchProviderOutputPort;
import com.github.devsombrero.priceradar.application.port.out.SearchResultCacheOutputPort;
import com.github.devsombrero.priceradar.application.usecase.GetProductDetailsUseCase;
import com.github.devsombrero.priceradar.application.usecase.SearchProductsUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCaseConfiguration {

    @Bean
    public SearchProductsInputPort searchProductsUseCase(
            SearchProviderOutputPort searchProviderOutputPort,
            SearchResultCacheOutputPort searchResultCacheOutputPort
    ) {
        return new SearchProductsUseCase(
                searchProviderOutputPort,
                searchResultCacheOutputPort
        );
    }

    @Bean
    public GetProductDetailsInputPort getProductDetailsUseCase(
            SearchResultCacheOutputPort searchResultCacheOutputPort
    ) {
        return new GetProductDetailsUseCase(searchResultCacheOutputPort);
    }
}
