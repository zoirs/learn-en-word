package com.zoirs.learn_en_word.dto.wordcard;

import com.fasterxml.jackson.annotation.JsonProperty;

import com.zoirs.learn_en_word.api.dto.skyeng.Meaning;
import com.zoirs.learn_en_word.api.dto.skyeng.Translation;
import lombok.Getter;
import lombok.Setter;

/** The dictionary Meaning contract with the lemma and context translation. */
@Getter
@Setter
public class WordCardResponse extends Meaning {
    private String lemma;
    private String lemmaTranslation;
    private Translation contextWordTranslation;

    @JsonProperty("context_translation")
    private String contextTranslation;
}
