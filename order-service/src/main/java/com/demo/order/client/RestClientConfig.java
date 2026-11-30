package com.demo.order.client;

import org.springframework.boot.autoconfigure.web.client.RestClientBuilderConfigurer;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder(RestClientBuilderConfigurer configurer) {
        // Defining our own RestClient.Builder bean suppresses Boot's auto-configured one
        // (see RestClientAutoConfiguration), which is where Boot wires in the Observation/
        // tracing interceptors. Running the builder through the same configurer keeps
        // trace-context propagation (and message converters) working on this load-balanced client.
        return configurer.configure(RestClient.builder());
    }
}
