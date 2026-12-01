package com.soil_humidity_api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient weatherWebClient() {
        return WebClient.builder().baseUrl("https://api.open-meteo.com/v1/forecast").build();
    }

    @Bean
    public WebClient geocodingWebClient() {
        return WebClient.builder().baseUrl("https://geocoding-api.open-meteo.com/v1/get").build();
    }
}
