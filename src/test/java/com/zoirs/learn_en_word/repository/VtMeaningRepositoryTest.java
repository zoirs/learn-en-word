package com.zoirs.learn_en_word.repository;

import com.zoirs.learn_en_word.LearnEnWordApplication;
import com.zoirs.learn_en_word.api.dto.skyeng.AlternativeTranslation;
import com.zoirs.learn_en_word.api.dto.skyeng.Example;
import com.zoirs.learn_en_word.api.dto.skyeng.Translation;
import com.zoirs.learn_en_word.entity.VtMeaning;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@ContextConfiguration(classes = LearnEnWordApplication.class)
class VtMeaningRepositoryTest {
    @Autowired
    private VtMeaningRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void findsFullCardAndReadsStructuredColumnsFromPostgres() {
        VtMeaning full = card();
        full.setFullCard(true);
        full.setLemmaTranslation("бежать");
        full.setContextWordTranslationNote("Движение бегом");
        full.setDefinition("To move quickly on foot.");
        full.setExamples(List.of(new Example("I run every day.", null)));
        full.setAlternativeTranslations(List.of(new AlternativeTranslation("jog",
                new Translation("бежать трусцой", ""))));
        repository.save(full);
        repository.saveAndFlush(card());
        entityManager.clear();

        assertTrue(repository.existsContextCard("running", "бежит", "en", "ru"));
        var matches = repository.findContextCards("running", "бежит", "en", "ru", PageRequest.of(0, 1));
        assertEquals(List.of(full.getId()), matches.stream().map(VtMeaning::getId).toList());
        VtMeaning saved = matches.getFirst();
        assertEquals("бежать", saved.getLemmaTranslation());
        assertEquals("Движение бегом", saved.getContextWordTranslationNote());
        assertEquals(full.getDefinition(), saved.getDefinition());
        assertEquals(full.getExamples(), saved.getExamples());
        assertEquals(full.getAlternativeTranslations(), saved.getAlternativeTranslations());
    }

    private VtMeaning card() {
        VtMeaning meaning = new VtMeaning();
        meaning.setWord("run");
        meaning.setLemma("run");
        meaning.setTranslation("бежать");
        meaning.setContextWord("running");
        meaning.setContextWordTranslation("бежит");
        meaning.setContext("She is running.");
        meaning.setContextTranslation("Она бежит.");
        meaning.setLanguageLearning("en");
        meaning.setLanguageNative("ru");
        meaning.setPartOfSpeechCode("v");
        meaning.setDifficultyLevel(0);
        meaning.setTranscription("/rʌn/");
        return meaning;
    }
}
