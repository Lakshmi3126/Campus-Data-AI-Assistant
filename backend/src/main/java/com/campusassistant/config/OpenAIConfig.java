package com.campusassistant.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class OpenAIConfig {

    @Value("${openai.api.key:}")
    private String apiKey;

    @Value("${openai.model:nvidia/nemotron-3.5-super-vl:free}")
    private String model;

    @Value("${openai.api.url:https://openrouter.ai/api/v1/chat/completions}")
    private String apiUrl;

    @Value("${openai.timeout.seconds:90}")
    private int timeoutSeconds;

    @Bean
    public RestClient openAiRestClient() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "OPENROUTER_API_KEY is missing. Check the project-root .env file."
            );
        }
        apiKey = apiKey.trim();
        if (!apiKey.startsWith("sk-or-")) {
            throw new IllegalStateException(
                    "The configured key does not look like an OpenRouter key. "
                    + "Check OPENROUTER_API_KEY in the project-root .env file."
            );
        }

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));

        System.out.println("OpenRouter key loaded: YES");
        System.out.println("OpenRouter key length: " + apiKey.length());
        System.out.println("OpenRouter model: " + model);
        System.out.println("OpenRouter URL: " + apiUrl);

        return RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl(apiUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    public String getApiKey() { return apiKey; }
    public String getModel() { return model; }
    public String getApiUrl() { return apiUrl; }
    public int getTimeoutSeconds() { return timeoutSeconds; }
}