package com.zoirs.learn_en_word.dto.wordcard;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResolveWordCardRequest(
        @NotBlank @Size(max = 200) String word,
        @NotBlank String translate,
        @NotBlank @Size(max = 10000) String context,
        @JsonAlias("sourceLanguage") @NotBlank @Size(max = 50) String languageLearning,
        @JsonAlias("targetLanguage") @NotBlank @Size(max = 50) String languageNative
) {
}
