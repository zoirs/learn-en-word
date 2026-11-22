package com.zoirs.learn_en_word.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Service
public class VtOnboardingTextService {

    private final Map<String, Map<Integer, String>> texts;

    public VtOnboardingTextService(ObjectMapper objectMapper) throws IOException {
        try (var input = new ClassPathResource("vt/onboarding-texts.json").getInputStream()) {
            Map<String, Map<Integer, String>> loaded = objectMapper.readValue(input, new TypeReference<>() {});
            Map<String, Map<Integer, String>> immutableTexts = new LinkedHashMap<>();
            loaded.forEach((language, levels) -> immutableTexts.put(language,
                    Collections.unmodifiableMap(new LinkedHashMap<>(levels))));
            texts = Collections.unmodifiableMap(immutableTexts);
        }
    }

    public Map<Integer, String> getTexts(String language) {
        Map<Integer, String> levels = texts.get(language.trim().toLowerCase(Locale.ROOT));
        if (levels == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Unsupported language code. Supported languages: " + String.join(", ", texts.keySet()));
        }
        return levels;
    }
}
