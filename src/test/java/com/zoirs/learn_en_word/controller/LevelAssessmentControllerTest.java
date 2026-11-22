package com.zoirs.learn_en_word.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zoirs.learn_en_word.api.dto.skyeng.AlternativeTranslation;
import com.zoirs.learn_en_word.api.dto.skyeng.Example;
import com.zoirs.learn_en_word.api.dto.skyeng.Meaning;
import com.zoirs.learn_en_word.entity.VtMeaning;
import com.zoirs.learn_en_word.repository.VtMeaningRepository;
import com.zoirs.learn_en_word.service.DictionaryCacheService;
import com.zoirs.learn_en_word.service.InitialWordsService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LevelAssessmentControllerTest {
    private static final String ENDPOINT = "/api/level-assessment/v3/initial-words";
    private static final List<String> LANGUAGES = List.of("en", "de", "es", "fr", "ja", "ko", "ru");
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static List<VtMeaning> seeds;
    private final DictionaryCacheService dictionary = mock(DictionaryCacheService.class);
    private final VtMeaningRepository repository = mock(VtMeaningRepository.class);
    private InitialWordsService service;
    private MockMvc mvc;

    @BeforeAll
    static void readMigrationData() throws Exception {
        String sql;
        try (var input = new ClassPathResource("db/changelog/db.changelog-master.sql").getInputStream()) {
            sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        JsonNode seedRows = MAPPER.readTree(sql.split("\\$initial_words\\$")[1]);
        seeds = new ArrayList<>();
        for (JsonNode row : seedRows) {
            VtMeaning meaning = new VtMeaning();
            meaning.setId(row.path("id").asInt());
            meaning.setWord(row.path("lemma").asText());
            meaning.setContextWord(row.path("word").asText());
            meaning.setContext(row.path("context").asText());
            meaning.setContextWordExample(meaning.getContext());
            meaning.setLanguageLearning(row.path("source_language").asText());
            meaning.setLanguageNative(row.path("target_language").asText());
            meaning.setLemma(row.path("lemma").asText());
            meaning.setTranslation(row.path("translation").asText());
            meaning.setLemmaTranslation(meaning.getTranslation());
            meaning.setContextWordTranslation(meaning.getTranslation());
            meaning.setContextWordTranslationNote(row.path("context_word_translation_note").asText(null));
            meaning.setPartOfSpeechCode(row.path("part_of_speech_code").asText());
            meaning.setContextTranslation(row.path("context_translation").asText());
            meaning.setDifficultyLevel(row.path("difficulty_level").asInt());
            meaning.setTranscription(row.path("transcription").asText());
            meaning.setFullCard(true);
            meaning.setPrefix(row.path("prefix").asText(null));
            meaning.setMnemonics(row.path("mnemonics").asText(null));
            meaning.setDefinition(row.path("definition").asText(null));
            meaning.setDefinitionSoundUrl(row.path("definition_sound_url").asText(null));
            meaning.setExamples(MAPPER.readerForListOf(Example.class).readValue(row.path("examples")));
            meaning.setAlternativeTranslations(MAPPER.readerForListOf(AlternativeTranslation.class)
                    .readValue(row.path("alternative_translations")));
            seeds.add(meaning);
        }
    }

    @BeforeEach
    void setUp() {
        service = new InitialWordsService(repository);
        mvc = MockMvcBuilders.standaloneSetup(new LevelAssessmentController(dictionary, service)).build();
        when(repository.findAllById(anyList())).thenAnswer(invocation -> {
            List<Integer> ids = invocation.getArgument(0);
            var found = new ArrayList<>(seeds.stream().filter(seed -> ids.contains(seed.getId())).toList());
            Collections.reverse(found); // findAllById does not promise request order.
            return found;
        });
    }

    static Stream<String[]> presetPairs() {
        return LANGUAGES.stream().flatMap(nativeLanguage -> LANGUAGES.stream()
                .filter(learning -> !nativeLanguage.equals(learning))
                .filter(learning -> !(nativeLanguage.equals("ru") && learning.equals("en")))
                .map(learning -> new String[]{nativeLanguage, learning}));
    }

    @ParameterizedTest
    @MethodSource("presetPairs")
    void controllerIdsMatchMigrationAndCardsAreReturnedInOrder(String nativeLanguage, String learning) throws Exception {
        var expected = seeds.stream().filter(seed -> seed.getLanguageNative().equals(nativeLanguage)
                && seed.getLanguageLearning().equals(learning)).toList();
        JsonNode result = response(nativeLanguage, learning);
        assertEquals(3, result.path("errorCount").asInt());
        JsonNode words = result.path("words");
        assertEquals(18, expected.size());
        assertEquals(18, words.size());
        var ids = new HashSet<Integer>();
        int[] counts = new int[6];
        for (int i = 0; i < words.size(); i++) {
            JsonNode word = words.get(i);
            var seed = expected.get(i);
            assertEquals(seed.getId().intValue(), word.path("id").asInt());
            assertEquals(seed.getWord(), word.path("text").asText());
            assertEquals(seed.getTranslation(), word.path("translation").path("text").asText());
            assertEquals(seed.getContextTranslation(), word.path("context_translation").asText());
            assertEquals(seed.getDifficultyLevel().intValue(), word.path("difficultyLevel").asInt());
            counts[word.path("difficultyLevel").asInt()]++;
            assertTrue(ids.add(word.path("id").asInt()));
            assertTrue(word.path("id").asInt() >= 2147482910);
            assertTrue(word.path("wordId").isNull());
            assertTrue(word.path("soundUrl").isNull());
            assertTrue(word.path("mnemonics").isNull());
            assertFalse(word.path("transcription").asText().isBlank());
            assertEquals(seed.getLemmaTranslation(), word.path("lemmaTranslation").asText());
            assertEquals(seed.getDefinition(), word.path("definition").path("text").asText());
            assertEquals(MAPPER.valueToTree(seed.getExamples()), word.path("examples"));
        }
        assertArrayEquals(new int[]{3, 3, 3, 3, 3, 3}, counts);
        verify(repository).findAllById(expected.stream().map(VtMeaning::getId).toList());
        verifyNoInteractions(dictionary);
    }

    @Test
    void seedIdsDescendFromMaxIntAndContainCardDetails() {
        assertEquals(738, seeds.size());
        var concepts = List.of("justify", "dog", "mother", "book", "yesterday", "job", "holiday", "advice",
                "borrow", "nervous", "reduce", "behaviour", "despite", "imply", "implement", "obfuscate",
                "intransigent", "fastidious");
        var english = seeds.stream().filter(seed -> seed.getLanguageLearning().equals("en")
                && seed.getLanguageNative().equals("de")).map(VtMeaning::getWord).toList();
        assertEquals(concepts, english);
        for (int i = 0; i < seeds.size(); i++) {
            var seed = seeds.get(i);
            assertEquals(Integer.MAX_VALUE - i, seed.getId().intValue());
            assertNotEquals(seed.getLanguageLearning(), seed.getLanguageNative());
            assertFalse(seed.getLanguageLearning().equals("en") && seed.getLanguageNative().equals("ru"));
            assertFalse(seed.getDefinition().isBlank());
            assertFalse(seed.getExamples().isEmpty());
            assertFalse(seed.getContext().isBlank());
        }
    }

    @Test
    void russianEnglishUsesExactlyTheLegacyResponseAndIds() throws Exception {
        Meaning dog = new Meaning();
        dog.setId(185522);
        dog.setText("dog");
        when(dictionary.getMeanings(anyList())).thenReturn(List.of(dog));
        JsonNode legacy = MAPPER.readTree(mvc.perform(get("/api/level-assessment/v2/initial-words"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(legacy, response(" RU ", " EN "));
        verify(dictionary, times(2)).getMeanings(List.of(185522, 192984, 113022, 218132, 27657, 162704,
                188460, 87724, 55378, 61001, 81871, 227998, 24452, 62337, 19918, 181891, 30610, 31920));
        verifyNoInteractions(repository);
    }

    @Test
    void normalizesCodesAndPreservesUnicode() throws Exception {
        assertEquals(response("en", "ja"), response(" EN ", " JA "));
        assertEquals("犬", response("en", "ja").path("words").get(1).path("text").asText());
        assertEquals("개", response("en", "ko").path("words").get(1).path("text").asText());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "it", "en-US", "english"})
    void rejectsInvalidCodesInEitherParameter(String code) throws Exception {
        mvc.perform(get(ENDPOINT).param("language_native", code).param("language_learning", "en"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(ENDPOINT).param("language_native", "en").param("language_learning", code))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(dictionary, repository);
    }

    @ParameterizedTest
    @ValueSource(strings = {"en", "de", "es", "fr", "ja", "ko", "ru"})
    void rejectsIdenticalLanguages(String language) throws Exception {
        mvc.perform(get(ENDPOINT).param("language_native", language).param("language_learning", language))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(dictionary, repository);
    }

    @Test
    void requiresBothParameters() throws Exception {
        mvc.perform(get(ENDPOINT)).andExpect(status().isBadRequest());
        mvc.perform(get(ENDPOINT).param("language_native", "en")).andExpect(status().isBadRequest());
        mvc.perform(get(ENDPOINT).param("language_learning", "en")).andExpect(status().isBadRequest());
    }

    @Test
    void missingMigrationDoesNotReturnPartialAssessment() {
        when(repository.findAllById(anyList())).thenReturn(List.of());
        var error = assertThrows(IllegalStateException.class,
                () -> service.getWords(List.of(Integer.MAX_VALUE), "en", "de"));
        assertTrue(error.getMessage().contains("seed_vt_initial_words.sql"));
    }

    @Test
    void rejectsStoredCardFromWrongLanguagePair() {
        when(repository.findAllById(anyList())).thenReturn(List.of(seeds.get(0)));
        assertThrows(IllegalStateException.class,
                () -> service.getWords(List.of(Integer.MAX_VALUE), "de", "en"));
    }

    @Test
    void returnedCardsDoNotMutateStoredDetails() {
        var words = service.getWords(List.of(Integer.MAX_VALUE), "en", "de");
        words.get(0).getExamples().get(0).setText("changed");
        words.get(0).getTranslation().setText("changed");
        var fresh = service.getWords(List.of(Integer.MAX_VALUE), "en", "de");
        assertNotEquals("changed", fresh.get(0).getExamples().get(0).getText());
        assertEquals("justify", fresh.get(0).getTranslation().getText());
    }

    private JsonNode response(String nativeLanguage, String learning) throws Exception {
        return MAPPER.readTree(mvc.perform(get(ENDPOINT)
                        .param("language_native", nativeLanguage).param("language_learning", learning))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }
}
