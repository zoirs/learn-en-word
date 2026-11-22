package com.zoirs.learn_en_word.dto.wordcard;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.zoirs.learn_en_word.api.dto.skyeng.Translation;

public record ShortWordCardResponse(
        Integer id,
        String text,
        Translation translation,
        @JsonProperty("context_translation") String contextTranslation,
        String updatedAt,
        boolean fullCardExists
) {
}
