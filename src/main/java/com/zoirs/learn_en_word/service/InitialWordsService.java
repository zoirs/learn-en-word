package com.zoirs.learn_en_word.service;

import com.zoirs.learn_en_word.api.dto.skyeng.Meaning;
import com.zoirs.learn_en_word.entity.VtMeaning;
import com.zoirs.learn_en_word.repository.VtMeaningRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InitialWordsService {
    private static final Set<String> LANGUAGES = Set.of("en", "de", "es", "fr", "ja", "ko", "ru");
    private final VtMeaningRepository meaningRepository;

    public void validateLanguages(String nativeLanguage, String learningLanguage) {
        String nativeCode = normalize(nativeLanguage);
        String learningCode = normalize(learningLanguage);
        if (!LANGUAGES.contains(nativeCode) || !LANGUAGES.contains(learningCode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Supported language codes: en, de, es, fr, ja, ko, ru");
        }
        if (nativeCode.equals(learningCode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "language_native and language_learning must differ");
        }
    }

    public boolean isLegacyPair(String nativeLanguage, String learningLanguage) {
        return "ru".equals(normalize(nativeLanguage)) && "en".equals(normalize(learningLanguage));
    }

    public String languagePair(String nativeLanguage, String learningLanguage) {
        return normalize(nativeLanguage) + "-" + normalize(learningLanguage);
    }

    public List<Meaning> getWords(List<Integer> ids, String nativeLanguage, String learningLanguage) {
        validateLanguages(nativeLanguage, learningLanguage);
        Map<Integer, VtMeaning> meanings = meaningRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(VtMeaning::getId, Function.identity()));
        // Repository results are unordered; preserve the controller's assessment order.
        return ids.stream().<Meaning>map(id -> {
            VtMeaning meaning = meanings.get(id);
            if (meaning == null || !normalize(learningLanguage).equals(meaning.getLanguageLearning())
                    || !normalize(nativeLanguage).equals(meaning.getLanguageNative())
                    || !meaning.isFullCard()) {
                throw new IllegalStateException("Missing or invalid initial VtMeaning " + id
                        + "; apply seed_vt_initial_words.sql");
            }
            return WordCardService.toResponse(meaning);
        }).toList();
    }

    private static String normalize(String language) {
        return language == null ? "" : language.trim().toLowerCase(Locale.ROOT);
    }
}
