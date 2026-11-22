package com.zoirs.learn_en_word.entity;

import com.zoirs.learn_en_word.model.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "vt_meanings_short")
@Getter
@Setter
public class VtMeaningShort extends BaseEntity {

    @Column(nullable = false, columnDefinition = "text")
    private String word;

    @Column(nullable = false, columnDefinition = "text")
    private String context;

    @Column(name = "source_language", nullable = false, length = 50)
    private String languageLearning;

    @Column(name = "target_language", nullable = false, length = 50)
    private String languageNative;

    @Column(nullable = false, columnDefinition = "text")
    private String translation;

    @Column(name = "context_translation", nullable = false, columnDefinition = "text")
    private String contextTranslation;
}
