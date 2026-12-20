package com.github.devsombrero.priceradar.configuration;

import com.github.devsombrero.priceradar.application.port.in.SearchProductsInputPort;
import com.github.devsombrero.priceradar.application.port.out.SearchProviderOutputPort;
import com.github.devsombrero.priceradar.application.usecase.SearchProductsUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCaseConfiguration {

    @Bean
    public SearchProductsInputPort searchProductsUseCase(
            SearchProviderOutputPort searchProviderOutputPort
    ) {
        return new SearchProductsUseCase(searchProviderOutputPort);
    }
}
