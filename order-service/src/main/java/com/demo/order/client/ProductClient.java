package com.demo.order.client;

import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * "product-service" is not a hostname: it is the application name registered in Eureka.
 * Spring Cloud LoadBalancer resolves it to a live instance on every call (client-side
 * service discovery), so order-service never hardcodes product-service's host/port.
 */
@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(RestClient.Builder loadBalancedRestClientBuilder) {
        this.restClient = loadBalancedRestClientBuilder.baseUrl("http://product-service").build();
    }

    public ProductDto getProduct(Long productId, String authorizationHeader) {
        try {
            return restClient.get()
                    .uri("/api/products/{id}", productId)
                    .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                    .retrieve()
                    .body(ProductDto.class);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                return null;
            }
            throw ex;
        }
    }
}
