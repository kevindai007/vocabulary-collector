package com.vocab.collector.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AzureTranslationProvider implements TranslationProvider {

    @Value("${app.azure.translator.key}")
    private String key;

    @Value("${app.azure.translator.region}")
    private String region;

    @Value("${app.azure.translator.endpoint}")
    private String endpoint;

    private final RestClient.Builder restClientBuilder;
    private final ObjectMapper objectMapper;

    @Override
    @Cacheable(value = "translations", key = "{#text, #sourceLang, #targetLang}", unless = "#result == null")
    public String translate(String text, String sourceLang, String targetLang) {
        if (text == null || text.isBlank())
            return "";

        try {
            RestClient client = restClientBuilder.baseUrl(endpoint).build();

            // Azure expects an array of objects: [{"Text": "Hello"}]
            List<Map<String, String>> body = List.of(Map.of("Text", text));

            String response = client.post()
                    .uri(uriBuilder -> uriBuilder
                            .path("/translate")
                            .queryParam("api-version", "3.0")
                            .queryParam("from", sourceLang)
                            .queryParam("to", targetLang)
                            .build())
                    .header("Ocp-Apim-Subscription-Key", key)
                    .header("Ocp-Apim-Subscription-Region", region)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            // Parse response: [{"translations":[{"text":"你好","to":"zh-Hans"}]}]
            JsonNode root = objectMapper.readTree(response);
            if (root.isArray() && !root.isEmpty()) {
                JsonNode translations = root.get(0).get("translations");
                if (translations.isArray() && !translations.isEmpty()) {
                    return translations.get(0).get("text").asText();
                }
            }
        } catch (Exception e) {
            log.error("Translation failed for text: {}", text, e);
            // Fallback? Or throw? For now return null or original text.
            // Requirement says "Availability / Resilience". Return null so it can be
            // handled or retried?
            // Or return original text but that might be confusing.
        }
        return null;
    }
}
