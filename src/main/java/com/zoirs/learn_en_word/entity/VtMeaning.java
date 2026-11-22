package com.zoirs.learn_en_word.entity;

import com.zoirs.learn_en_word.api.dto.skyeng.AlternativeTranslation;
import com.zoirs.learn_en_word.api.dto.skyeng.Example;
import com.zoirs.learn_en_word.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.List;

@Entity
@Table(name = "vt_meanings")
@Getter
@Setter
@NoArgsConstructor
public class VtMeaning extends BaseEntity {

    @Column(nullable = false, columnDefinition = "text")
    private String word;

    @Column(name = "context_word", columnDefinition = "text")
    private String contextWord;

    @Column(name = "context_word_translation", columnDefinition = "text")
    private String contextWordTranslation;

    @Column(name = "context_word_translation_note", columnDefinition = "text")
    private String contextWordTranslationNote;

    @Column(name = "context_word_example", columnDefinition = "text")
    private String contextWordExample;

    @Column(nullable = false, columnDefinition = "text")
    private String context;

    @Column(name = "source_language", nullable = false, length = 50)
    private String languageLearning;

    @Column(name = "target_language", nullable = false, length = 50)
    private String languageNative;

    @Column(nullable = false, columnDefinition = "text")
    private String lemma;

    @Column(nullable = false, columnDefinition = "text")
    private String translation;

    @Column(name = "lemma_translation", columnDefinition = "text")
    private String lemmaTranslation;

    @Column(name = "part_of_speech_code", nullable = false, columnDefinition = "text")
    private String partOfSpeechCode;

    @Column(name = "context_translation", nullable = false, columnDefinition = "text")
    private String contextTranslation;

    @Column(name = "difficulty_level", nullable = false)
    private Integer difficultyLevel;

    @Column(nullable = false, columnDefinition = "text")
    private String transcription;

    @Column(name = "full_card", nullable = false)
    private boolean fullCard;

    @Column(columnDefinition = "text")
    private String prefix;

    @Column(columnDefinition = "text")
    private String mnemonics;

    @Column(columnDefinition = "text")
    private String definition;

    @Column(name = "definition_sound_url", columnDefinition = "text")
    private String definitionSoundUrl;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<Example> examples;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "alternative_translations", columnDefinition = "jsonb")
    private List<AlternativeTranslation> alternativeTranslations;
}
