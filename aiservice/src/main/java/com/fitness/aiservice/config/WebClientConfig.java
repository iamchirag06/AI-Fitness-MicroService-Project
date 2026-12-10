package com.fitness.aiservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.util.retry.Retry;

import java.time.Duration;

@Configuration
public class WebClientConfig {

    @Bean
    WebClient.Builder webClientBuilder() {
        return WebClient.builder()
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .filter((request, next) -> next.exchange(request)
                        .timeout(Duration.ofSeconds(10))
                        .retryWhen(Retry.backoff(3, Duration.ofSeconds(1))
                                .filter(throwable -> throwable instanceof java.io.IOException
                                        || throwable instanceof org.springframework.web.reactive.function.client.WebClientRequestException
                                        || (throwable instanceof org.springframework.web.reactive.function.client.WebClientResponseException wcre
                                        && wcre.getStatusCode().is5xxServerError()))
                                .onRetryExhaustedThrow((retryBackoffSpec, retrySignal) -> retrySignal.failure())));
    }
}