package com.krikbuzz.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class GroqLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(GroqLlmClient.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(3);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String url;
    private final String model;

    public GroqLlmClient(ObjectMapper objectMapper,
                         @Value("${app.llm.api-key}") String apiKey,
                         @Value("${app.llm.url}") String url,
                         @Value("${app.llm.model}") String model) {
        this.objectMapper = objectMapper;
        this.apiKey = apiKey.trim();
        this.url = url;
        this.model = model;
    }

    @Override
    public Optional<String> complete(String systemPrompt, String userText) {
        return call(model, systemPrompt, userText, 300, TIMEOUT);
    }

    @Override
    public Optional<String> complete(String otherModel, String systemPrompt, String userText, int maxTokens) {
        return call(otherModel, systemPrompt, userText, maxTokens, Duration.ofSeconds(8));
    }

    private Optional<String> call(String modelName, String systemPrompt, String userText,
                                  int maxTokens, Duration timeout) {
        if (apiKey.isEmpty()) return Optional.empty();
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("model", modelName);
            body.put("messages", List.of(
                    Map.of("role", "system", "content", systemPrompt),
                    Map.of("role", "user", "content", userText)));
            body.put("temperature", 0);
            body.put("max_completion_tokens", maxTokens);
            // har model ke reasoning settings alag hain
            if (modelName.startsWith("qwen/")) {
                body.put("reasoning_effort", "none");
            } else {
                body.put("reasoning_effort", "low");
                body.put("include_reasoning", false);
            }

            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(timeout)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                log.warn("LLM call to {} failed with status {}", modelName, response.statusCode());
                return Optional.empty();
            }
            String answer = objectMapper.readTree(response.body())
                    .path("choices").path(0).path("message").path("content").asString("").trim();
            return answer.isEmpty() ? Optional.empty() : Optional.of(answer);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception e) {
            log.warn("LLM call failed: {}", e.toString());
            return Optional.empty();
        }
    }
}
