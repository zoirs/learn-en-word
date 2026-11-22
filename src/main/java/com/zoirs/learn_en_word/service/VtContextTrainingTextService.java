package com.zoirs.learn_en_word.service;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class VtContextTrainingTextService {

    private static final int MIN_LEVEL = 0;
    private static final int MAX_LEVEL = 9;
    private static final List<String> SUPPORTED_LANGUAGES = List.of("en", "de", "es", "fr", "ru", "ja", "ko");

    private final Map<String, Map<Integer, List<String>>> texts;

    public VtContextTrainingTextService(ObjectMapper objectMapper) throws IOException {
        Map<String, Map<Integer, List<String>>> loaded = new HashMap<>();
        for (String language : SUPPORTED_LANGUAGES) {
            var resource = new ClassPathResource("vt/context-training/" + language + ".json");
            try (var input = resource.getInputStream()) {
                loaded.put(language, objectMapper.readValue(input, new TypeReference<>() {}));
            }
        }
        texts = Map.copyOf(loaded);
    }

    public List<TrainingText> getTexts(String language, int level) {
        var levels = texts.get(language.trim().toLowerCase(Locale.ROOT));
        if (levels == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Unsupported language code. Supported languages: " + String.join(", ", SUPPORTED_LANGUAGES));
        }
        if (level < MIN_LEVEL || level > MAX_LEVEL) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Language level must be between 0 and 9");
        }

        return List.of(
                selectText(levels, Math.max(MIN_LEVEL, level - 1)),
                selectText(levels, level),
                selectText(levels, Math.min(MAX_LEVEL, level + 1)));
    }

    private TrainingText selectText(Map<Integer, List<String>> levels, int level) {
        var candidates = levels.getOrDefault(level, List.of());
        String text = candidates.isEmpty() ? null : candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        return new TrainingText(level, text);
    }

    public record TrainingText(int languageLevel, @JsonInclude(JsonInclude.Include.ALWAYS) String text) {
    }
}
