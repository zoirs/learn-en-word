package com.zoirs.learn_en_word.dto.wordcard;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WordCardRequest(
        @NotBlank @Size(max = 200) String word,
        @NotBlank @Size(max = 10000) String context,
        @JsonAlias("source_language") @NotBlank @Size(max = 50) String languageLearning,
        @JsonAlias("target_language") @NotBlank @Size(max = 50) String languageNative
) {
}
