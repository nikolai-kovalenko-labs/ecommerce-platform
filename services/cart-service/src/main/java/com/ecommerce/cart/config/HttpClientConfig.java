package com.ecommerce.cart.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class HttpClientConfig {

    @Bean
    public RestClient productRestClient(RestClient.Builder builder, @Value("${services.product.url}") String baseUrl) {
        // Always bound the time spent waiting on another service
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2_000);
        factory.setReadTimeout(3_000);
        return builder.baseUrl(baseUrl).requestFactory(factory).build();
    }
}
