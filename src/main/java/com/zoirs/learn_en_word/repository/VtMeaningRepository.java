package com.zoirs.learn_en_word.repository;

import com.zoirs.learn_en_word.entity.VtMeaning;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VtMeaningRepository extends JpaRepository<VtMeaning, Integer> {
    String CONTEXT_MATCH = """
            from VtMeaning m
            where coalesce(m.contextWord, m.word) = :word
              and coalesce(m.contextWordTranslation, m.translation) = :translation
              and m.languageLearning = :languageLearning
              and m.languageNative = :languageNative
              and m.fullCard = true
            """;

    @Query("select m " + CONTEXT_MATCH + "order by m.id desc")
    List<VtMeaning> findContextCards(
            @Param("word") String word, @Param("translation") String translation,
            @Param("languageLearning") String languageLearning, @Param("languageNative") String languageNative, Pageable page);

    @Query("select case when count(m) > 0 then true else false end " + CONTEXT_MATCH)
    boolean existsContextCard(
            @Param("word") String word, @Param("translation") String translation,
            @Param("languageLearning") String languageLearning, @Param("languageNative") String languageNative);
}
