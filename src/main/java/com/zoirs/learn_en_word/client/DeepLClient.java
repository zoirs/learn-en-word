package com.zoirs.learn_en_word.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.zoirs.learn_en_word.dto.wordcard.WordCardRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
@Slf4j
public class DeepLClient {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    private final RestClient restClient;
    private final String apiKey;

    @Autowired
    public DeepLClient(@Value("${deepl.api.key:}") String apiKey,
                       @Value("${deepl.api.url:https://api-free.deepl.com/v2/translate}") String apiUrl) {
        this(apiKey, apiUrl, RestClient.builder().requestFactory(requestFactory()));
    }

    DeepLClient(String apiKey, String apiUrl, RestClient.Builder builder) {
        this.apiKey = apiKey.strip();
        restClient = builder.baseUrl(apiUrl).build();
    }

    private static SimpleClientHttpRequestFactory requestFactory() {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(REQUEST_TIMEOUT);
        requestFactory.setReadTimeout(REQUEST_TIMEOUT);
        return requestFactory;
    }

    public Translations translate(WordCardRequest input) {
        if (apiKey.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "DeepL API key is not configured");
        }

        JsonNode response;
        try {
            response = restClient.post()
                    .header(HttpHeaders.AUTHORIZATION, "DeepL-Auth-Key " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "text", List.of(input.word(), input.context()),
                            "context", input.context(),
                            "source_lang", normalizeLanguage(input.languageLearning()).split("-", 2)[0],
                            "target_lang", targetLanguage(input.languageNative())))
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException e) {
            log.warn("DeepL word card request failed: status={}", e.getStatusCode().value());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to translate word card via DeepL");
        } catch (RestClientException e) {
            log.warn("DeepL word card request failed: exception={}", e.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to translate word card via DeepL");
        }

        JsonNode translations = response == null ? null : response.path("translations");
        if (translations == null || !translations.isArray() || translations.size() != 2) {
            throw invalidResponse();
        }
        return new Translations(translationText(translations.get(0)), translationText(translations.get(1)));
    }

    private static String translationText(JsonNode translation) {
        String text = translation.path("text").textValue();
        if (text == null || text.isBlank()) {
            throw invalidResponse();
        }
        return text;
    }

    private static ResponseStatusException invalidResponse() {
        log.warn("DeepL returned an invalid word card response");
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "DeepL returned an invalid word card response");
    }

    private static String normalizeLanguage(String code) {
        return code.strip().replace('_', '-').toUpperCase(Locale.ROOT);
    }

    private static String targetLanguage(String code) {
        String normalized = normalizeLanguage(code);
        return switch (normalized) {
            case "EN" -> "EN-US";
            case "PT" -> "PT-BR";
            default -> normalized;
        };
    }

    public record Translations(String word, String context) {
    }
}
