package com.zoirs.learn_en_word.dto.wordcard;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.zoirs.learn_en_word.api.dto.skyeng.AlternativeTranslation;
import com.zoirs.learn_en_word.api.dto.skyeng.Definition;
import com.zoirs.learn_en_word.api.dto.skyeng.Example;
import com.zoirs.learn_en_word.api.dto.skyeng.Translation;

import java.util.List;

public record GeneratedWordCard(
        String lemma,
        String lemmaTranslation,
        Translation translation,
        String partOfSpeechCode,
        @JsonProperty("context_translation") String contextTranslation,
        Integer difficultyLevel,
        String transcription,
        String prefix,
        String mnemonics,
        Definition definition,
        List<Example> examples,
        List<AlternativeTranslation> alternativeTranslations
) {
}
