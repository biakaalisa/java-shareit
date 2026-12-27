package ru.practicum.shareit.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.DefaultUriBuilderFactory;

import java.net.http.HttpClient;
import java.time.Duration;

@Component
public class RestTemplateFactory {
    private final String serverUrl;
    private final RestTemplateBuilder builder;
    private final HttpClient httpClient;

    public RestTemplateFactory(
            @Value("${shareit-server.url}") String serverUrl,
            RestTemplateBuilder builder) {
        this.serverUrl = serverUrl;
        this.builder = builder;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public RestTemplate create(String apiPrefix) {
        return builder
                .uriTemplateHandler(
                        new DefaultUriBuilderFactory(serverUrl + apiPrefix))
                .requestFactory(() -> {
                    JdkClientHttpRequestFactory factory =
                            new JdkClientHttpRequestFactory(httpClient);

                    factory.setReadTimeout(Duration.ofSeconds(10));

                    return factory;
                })
                .build();
    }
}