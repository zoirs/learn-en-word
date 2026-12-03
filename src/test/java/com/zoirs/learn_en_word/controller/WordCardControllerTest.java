package com.zoirs.learn_en_word.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zoirs.learn_en_word.client.ChatGPTClient;
import com.zoirs.learn_en_word.client.DeepLClient;
import com.zoirs.learn_en_word.dto.chatgpt.ChatGPTRequest;
import com.zoirs.learn_en_word.dto.wordcard.GeneratedWordCard;
import com.zoirs.learn_en_word.dto.wordcard.WordCardRequest;
import com.zoirs.learn_en_word.entity.VtMeaning;
import com.zoirs.learn_en_word.entity.VtMeaningShort;
import com.zoirs.learn_en_word.repository.VtMeaningRepository;
import com.zoirs.learn_en_word.repository.VtMeaningShortRepository;
import com.zoirs.learn_en_word.service.WordCardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class WordCardControllerTest {

    private static final String INPUT = """
            {"word":"running","context":"She is running in the park.",
             "languageLearning":"en","languageNative":"ru"}
            """;
    private static final String CARD = """
            {"lemma":"run","lemmaTranslation":"бежать",
             "translation":{"text":"бежит","note":"Движение бегом"},"partOfSpeechCode":"v",
             "context_translation":"Она бежит в парке.","difficultyLevel":0,"transcription":"/rʌn/",
             "prefix":"to","mnemonics":"Представьте бегуна.",
             "definition":{"text":"To move quickly on foot."},
             "examples":[{"text":"She is running in the park."},{"text":"I run every day."}],
             "alternativeTranslations":[{"text":"jog","translation":{"text":"бежать трусцой","note":""}}]}
            """;

    private final ObjectMapper mapper = new ObjectMapper();
    private ChatGPTClient client;
    private DeepLClient deepLClient;
    private VtMeaningRepository repository;
    private VtMeaningShortRepository shortRepository;
    private static final Integer SAVED_ID = 123;
    private static final LocalDateTime UPDATED_AT = LocalDateTime.of(2026, 11, 8, 12, 0);
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        client = mock(ChatGPTClient.class);
        deepLClient = mock(DeepLClient.class);
        repository = mock(VtMeaningRepository.class);
        shortRepository = mock(VtMeaningShortRepository.class);
        when(repository.save(any(VtMeaning.class))).thenAnswer(invocation -> {
            VtMeaning meaning = invocation.getArgument(0);
            meaning.setId(SAVED_ID);
            meaning.setUpdatedAt(UPDATED_AT);
            return meaning;
        });
        var service = new WordCardService(client, deepLClient, mapper, repository, shortRepository);
        mvc = MockMvcBuilders.standaloneSetup(new WordCardController(service))
                .build();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void generatesCardUsingLunaAndStrictSchema(boolean legacyFieldNames) throws Exception {
        when(client.generateResponse(any())).thenReturn(completion(CARD, "stop"));
        var expected = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.readTree(CARD);
        expected.put("id", SAVED_ID);
        expected.put("text", "run");
        expected.put("contextWord", "running");
        expected.put("contextWordExample", "She is running in the park.");
        expected.set("contextWordTranslation", expected.get("translation"));
        expected.set("translation", mapper.readTree("""
                {"text":"бежать","note":""}
                """));
        expected.put("updatedAt", UPDATED_AT.toString());

        String requestBody = legacyFieldNames
                ? INPUT.replace("languageLearning", "source_language").replace("languageNative", "target_language")
                : INPUT;
        var result = mvc.perform(post("/api/vt/word-cards").contentType(MediaType.APPLICATION_JSON).content(requestBody))
                .andExpect(status().isOk())
                .andExpect(content().json(expected.toString(), false))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.text").value("run"))
                .andExpect(jsonPath("$.contextWord").value("running"))
                .andExpect(jsonPath("$.contextWordTranslation.text").value("бежит"))
                .andExpect(jsonPath("$.lemma").value("run"))
                .andExpect(jsonPath("$.lemmaTranslation").value("бежать"))
                .andExpect(jsonPath("$.images").isEmpty())
                .andExpect(jsonPath("$.meaningsWithSimilarTranslation").isEmpty())
                .andReturn();

        JsonNode fullCard = mapper.readTree(result.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        var actualFields = new HashSet<String>();
        fullCard.fieldNames().forEachRemaining(actualFields::add);
        var meaningFields = new HashSet<String>();
        mapper.valueToTree(new com.zoirs.learn_en_word.api.dto.skyeng.Meaning()).fieldNames()
                .forEachRemaining(meaningFields::add);
        meaningFields.add("context_translation");
        meaningFields.add("contextWord");
        meaningFields.add("contextWordExample");
        meaningFields.add("contextWordTranslation");
        meaningFields.add("lemma");
        meaningFields.add("lemmaTranslation");
        assertEquals(meaningFields, actualFields);

        ArgumentCaptor<VtMeaning> meaningCaptor = ArgumentCaptor.forClass(VtMeaning.class);
        verify(repository).save(meaningCaptor.capture());
        VtMeaning saved = meaningCaptor.getValue();
        assertEquals("run", saved.getWord());
        assertEquals("running", saved.getContextWord());
        assertEquals("бежит", saved.getContextWordTranslation());
        assertEquals("She is running in the park.", saved.getContext());
        assertEquals("She is running in the park.", saved.getContextWordExample());
        assertEquals("en", saved.getLanguageLearning());
        assertEquals("ru", saved.getLanguageNative());
        assertEquals("run", saved.getLemma());
        assertEquals("бежать", saved.getTranslation());
        assertEquals("v", saved.getPartOfSpeechCode());
        assertEquals("Она бежит в парке.", saved.getContextTranslation());
        assertEquals(0, saved.getDifficultyLevel());
        assertEquals("/rʌn/", saved.getTranscription());
        var generated = mapper.readValue(CARD, GeneratedWordCard.class);
        assertTrue(saved.isFullCard());
        assertEquals(generated.lemmaTranslation(), saved.getLemmaTranslation());
        assertEquals(generated.translation().getNote(), saved.getContextWordTranslationNote());
        assertEquals(generated.prefix(), saved.getPrefix());
        assertEquals(generated.mnemonics(), saved.getMnemonics());
        assertEquals(generated.definition().getText(), saved.getDefinition());
        assertEquals(generated.examples(), saved.getExamples());
        assertEquals(generated.alternativeTranslations(), saved.getAlternativeTranslations());

        ArgumentCaptor<ChatGPTRequest> captor = ArgumentCaptor.forClass(ChatGPTRequest.class);
        verify(client).generateResponse(captor.capture());
        JsonNode request = mapper.valueToTree(captor.getValue());
        assertEquals("gpt-6-luna", request.path("model").asText());
        assertEquals("none", request.path("reasoning_effort").asText());
        assertFalse(request.has("temperature"));
        assertEquals(mapper.readTree(INPUT), mapper.readTree(
                request.path("messages").get(1).path("content").asText()));
        assertEquals("json_schema", request.path("response_format").path("type").asText());
        JsonNode schema = request.path("response_format").path("json_schema");
        assertTrue(schema.path("strict").asBoolean());
        assertEquals(12, schema.path("schema").path("required").size());
        assertEquals("string", schema.path("schema").path("properties")
                .path("lemmaTranslation").path("type").asText());
        assertEquals("integer", schema.path("schema").path("properties")
                .path("difficultyLevel").path("type").asText());
        assertFalse(schema.path("schema").path("additionalProperties").asBoolean());
        verifyNoMoreInteractions(repository);
        verifyNoInteractions(deepLClient, shortRepository);
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            en, English learning-language rules:
            ' DE ', German learning-language rules:
            es, Spanish learning-language rules:
            fr, French learning-language rules:
            ja, Japanese learning-language rules:
            ko, Korean learning-language rules:
            ru, Russian learning-language rules:
            it, Use a conventional standalone dictionary marker from languageLearning when one applies.
            """)
    void selectsTheInstructionForTheLearningLanguage(String languageLearning, String expectedInstruction)
            throws Exception {
        when(client.generateResponse(any())).thenReturn(completion(CARD, "stop"));
        var requestBody = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.readTree(INPUT);
        requestBody.put("languageLearning", languageLearning);
        if ("ru".equals(languageLearning)) {
            requestBody.put("languageNative", "en");
        }

        mvc.perform(post("/api/vt/word-cards").contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody.toString()))
                .andExpect(status().isOk());

        ArgumentCaptor<ChatGPTRequest> captor = ArgumentCaptor.forClass(ChatGPTRequest.class);
        verify(client).generateResponse(captor.capture());
        JsonNode systemMessage = mapper.valueToTree(captor.getValue()).path("messages").get(0);
        assertEquals("system", systemMessage.path("role").asText());
        assertTrue(systemMessage.path("content").asText().contains(expectedInstruction));
    }

    @Test
    void savesRequestedTranslationAndReusesFullCardOnNextRequest() throws Exception {
        String input = """
                {"word":"running","translate":"она бежит","context":"She is running in the park.",
                 "languageLearning":"en","languageNative":"ru"}
                """;
        AtomicReference<VtMeaning> stored = new AtomicReference<>();
        when(repository.findContextCards("running", "она бежит", "en", "ru", PageRequest.of(0, 1)))
                .thenAnswer(invocation -> stored.get() == null ? List.of() : List.of(stored.get()));
        when(repository.save(any(VtMeaning.class))).thenAnswer(invocation -> {
            VtMeaning meaning = invocation.getArgument(0);
            meaning.setId(SAVED_ID);
            stored.set(meaning);
            return meaning;
        });
        when(client.generateResponse(any())).thenReturn(completion(CARD, "stop"));

        var first = mvc.perform(post("/api/vt/word-cards/save").contentType(MediaType.APPLICATION_JSON).content(input))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(SAVED_ID))
                .andExpect(jsonPath("$.text").value("run"))
                .andExpect(jsonPath("$.translation.text").value("бежать"))
                .andExpect(jsonPath("$.contextWord").value("running"))
                .andExpect(jsonPath("$.contextWordExample").value("She is running in the park."))
                .andExpect(jsonPath("$.contextWordTranslation.text").value("она бежит"))
                .andExpect(jsonPath("$.lemmaTranslation").value("бежать"))
                .andExpect(jsonPath("$.definition.text").value("To move quickly on foot."))
                .andReturn();

        mvc.perform(post("/api/vt/word-cards/save").contentType(MediaType.APPLICATION_JSON)
                        .content(input.replace("She is running in the park.", "She is running at home.")))
                .andExpect(status().isOk())
                .andExpect(content().json(first.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8), true));

        assertEquals("бежать", stored.get().getTranslation());
        assertEquals("она бежит", stored.get().getContextWordTranslation());
        assertEquals("Движение бегом", stored.get().getContextWordTranslationNote());
        assertEquals("бежать", stored.get().getLemmaTranslation());
        ArgumentCaptor<ChatGPTRequest> request = ArgumentCaptor.forClass(ChatGPTRequest.class);
        verify(client).generateResponse(request.capture());
        JsonNode messages = mapper.valueToTree(request.getValue()).path("messages");
        assertEquals("она бежит", mapper.readTree(messages.get(1).path("content").asText()).path("translate").asText());
        verify(repository).save(any(VtMeaning.class));
        verifyNoInteractions(deepLClient, shortRepository);
    }

    @Test
    void returnsSavedCardCreatedBeforeLemmaTranslationWasAdded() throws Exception {
        var meaning = new VtMeaning();
        meaning.setId(SAVED_ID);
        meaning.setWord("running");
        meaning.setContext("She is running to catch the bus.");
        meaning.setLemma("run");
        meaning.setTranslation("бежит");
        meaning.setContextWordTranslation("бежит");
        meaning.setContextWordTranslationNote("Движение бегом");
        meaning.setFullCard(true);
        when(repository.findContextCards("running", "бежит", "en", "ru", PageRequest.of(0, 1)))
                .thenReturn(List.of(meaning));

        mvc.perform(post("/api/vt/word-cards/save").contentType(MediaType.APPLICATION_JSON).content("""
                {"word":"running","translate":"бежит","context":"She is running in the park.",
                 "sourceLanguage":"en","targetLanguage":"ru"}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(SAVED_ID))
                .andExpect(jsonPath("$.lemma").value("run"))
                .andExpect(jsonPath("$.contextWord").value("running"))
                .andExpect(jsonPath("$.contextWordExample").value("She is running to catch the bus."))
                .andExpect(jsonPath("$.translation.text").value("бежит"))
                .andExpect(jsonPath("$.translation.note").value("Движение бегом"))
                .andExpect(jsonPath("$.lemmaTranslation").value(org.hamcrest.Matchers.nullValue()));

        verifyNoInteractions(client, deepLClient, shortRepository);
        verify(repository, never()).save(any(VtMeaning.class));
    }

    @Test
    void saveRequiresTranslation() throws Exception {
        mvc.perform(post("/api/vt/word-cards/save").contentType(MediaType.APPLICATION_JSON).content("""
                {"word":"running","context":"She is running in the park.","languageLearning":"en","languageNative":"ru"}
                """))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client, repository);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void generatesAndSavesShortCardUsingDeepL(boolean fullCardExists) throws Exception {
        WordCardRequest input = mapper.readValue(INPUT, WordCardRequest.class);
        when(deepLClient.translate(input)).thenReturn(new DeepLClient.Translations("бежит", "Она бежит в парке."));
        when(repository.existsContextCard(
                "running", "бежит", "en", "ru")).thenReturn(fullCardExists);
        when(shortRepository.save(any(VtMeaningShort.class))).thenAnswer(invocation -> {
            VtMeaningShort meaning = invocation.getArgument(0);
            meaning.setId(SAVED_ID);
            meaning.setUpdatedAt(UPDATED_AT);
            return meaning;
        });

        mvc.perform(post("/api/vt/word-cards/short").contentType(MediaType.APPLICATION_JSON).content(INPUT))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"id":123,"text":"running","translation":{"text":"бежит","note":""},
                         "context_translation":"Она бежит в парке.","updatedAt":"2026-11-08T12:00","fullCardExists":%s}
                        """.formatted(fullCardExists), true));

        var captor = ArgumentCaptor.forClass(VtMeaningShort.class);
        verify(shortRepository).save(captor.capture());
        VtMeaningShort saved = captor.getValue();
        assertEquals(input.word(), saved.getWord());
        assertEquals(input.context(), saved.getContext());
        assertEquals(input.languageLearning(), saved.getLanguageLearning());
        assertEquals(input.languageNative(), saved.getLanguageNative());
        assertEquals("бежит", saved.getTranslation());
        assertEquals("Она бежит в парке.", saved.getContextTranslation());
        verify(repository).existsContextCard(
                "running", "бежит", "en", "ru");
        verifyNoMoreInteractions(repository);
        verifyNoInteractions(client);
    }

    @Test
    void doesNotSaveShortCardWhenDeepLFails() throws Exception {
        when(deepLClient.translate(any())).thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));

        mvc.perform(post("/api/vt/word-cards/short").contentType(MediaType.APPLICATION_JSON).content(INPUT))
                .andExpect(status().isBadGateway());

        verifyNoInteractions(client, repository, shortRepository);
    }

    @ParameterizedTest
    @ValueSource(strings = {"word", "context", "languageLearning", "languageNative"})
    void rejectsMissingOrBlankFieldsBeforeCallingOpenAi(String field) throws Exception {
        var input = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.readTree(INPUT);
        input.remove(field);
        mvc.perform(post("/api/vt/word-cards").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest());
        input.put(field, "   ");
        mvc.perform(post("/api/vt/word-cards").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(client, repository);
    }

    @ParameterizedTest
    @ValueSource(strings = {"not json", "null", "{}", "{\"choices\":[]}",
            "{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"refusal\":\"Cannot comply\"}}]}"})
    void rejectsInvalidOrRefusedCompletions(String response) throws Exception {
        when(client.generateResponse(any())).thenReturn(ResponseEntity.ok(response));
        expectBadGateway();
    }

    @ParameterizedTest
    @ValueSource(strings = {"not json", "null", "{}",
            "{\"lemma\":\"run\",\"translation\":\"бежать\",\"partOfSpeechCode\":\"verb\",\"context_translation\":\" \"}"})
    void rejectsMalformedOrIncompleteCards(String card) throws Exception {
        when(client.generateResponse(any())).thenReturn(completion(card, "stop"));
        expectBadGateway();
    }

    @Test
    void rejectsTruncatedOutputEvenIfContentIsValidJson() throws Exception {
        when(client.generateResponse(any())).thenReturn(completion(CARD, "length"));
        expectBadGateway();
    }

    @Test
    void handlesUpstreamHttpError() throws Exception {
        when(client.generateResponse(any())).thenReturn(ResponseEntity.status(429).body("{}"));
        expectBadGateway();
    }

    @Test
    void handlesTimeout() throws Exception {
        when(client.generateResponse(any())).thenThrow(new ResourceAccessException("Timed out"));
        expectBadGateway();
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "6", "1.5", "\"A1\"", "null", "true", "999999999999999999999999"})
    void rejectsInvalidDifficultyLevel(String level) throws Exception {
        var card = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.readTree(CARD);
        card.set("difficultyLevel", mapper.readTree(level));
        when(client.generateResponse(any())).thenReturn(completion(card.toString(), "stop"));
        expectBadGateway();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5})
    void acceptsMeaningDifficultyLevels(int level) throws Exception {
        var card = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.readTree(CARD);
        card.put("difficultyLevel", level);
        when(client.generateResponse(any())).thenReturn(completion(card.toString(), "stop"));
        mvc.perform(post("/api/vt/word-cards").contentType(MediaType.APPLICATION_JSON).content(INPUT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.difficultyLevel").value(level));
    }

    @ParameterizedTest
    @ValueSource(strings = {"n", "v", "j", "r", "prp", "prn", "crd", "ord", "cjc", "exc",
            "det", "abb", "x", "md", "ph", "phi"})
    void acceptsMeaningPartOfSpeechCodes(String code) throws Exception {
        var card = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.readTree(CARD);
        card.put("partOfSpeechCode", code);
        when(client.generateResponse(any())).thenReturn(completion(card.toString(), "stop"));
        mvc.perform(post("/api/vt/word-cards").contentType(MediaType.APPLICATION_JSON).content(INPUT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.partOfSpeechCode").value(code))
                .andExpect(jsonPath("$.part_of_speech").doesNotExist());
        var captor = ArgumentCaptor.forClass(VtMeaning.class);
        verify(repository).save(captor.capture());
        assertEquals(code, captor.getValue().getPartOfSpeechCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"verb", "noun", "adjective", "V", "unknown", " "})
    void rejectsInvalidPartOfSpeechCodes(String code) throws Exception {
        var card = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.readTree(CARD);
        card.put("partOfSpeechCode", code);
        when(client.generateResponse(any())).thenReturn(completion(card.toString(), "stop"));
        expectBadGateway();
    }

    @ParameterizedTest
    @ValueSource(strings = {"lemma", "lemmaTranslation", "translation", "partOfSpeechCode", "context_translation",
            "difficultyLevel", "transcription", "prefix", "mnemonics", "definition", "examples", "alternativeTranslations"})
    void rejectsMissingGeneratedFields(String field) throws Exception {
        var card = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.readTree(CARD);
        card.remove(field);
        when(client.generateResponse(any())).thenReturn(completion(card.toString(), "stop"));
        expectBadGateway();
    }

    @Test
    void rejectsBlankTranscription() throws Exception {
        var card = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.readTree(CARD);
        card.put("transcription", " ");
        when(client.generateResponse(any())).thenReturn(completion(card.toString(), "stop"));
        expectBadGateway();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"translation\":\"бежать\"}",
            "{\"translation\":{\"text\":\" \",\"note\":\"\"}}",
            "{\"translation\":{\"text\":\"бежать\"}}",
            "{\"lemmaTranslation\":\" \"}",
            "{\"definition\":null}",
            "{\"definition\":{\"text\":\"\",\"soundUrl\":\"fake\"}}",
            "{\"examples\":[]}",
            "{\"examples\":[{\"text\":\" \"}]}",
            "{\"examples\":[{\"text\":\"Example\",\"soundUrl\":\"fake\"}]}",
            "{\"alternativeTranslations\":null}",
            "{\"alternativeTranslations\":[{\"text\":\"jog\",\"translation\":\"бежать\"}]}",
            "{\"prefix\":null}"
    })
    void rejectsMalformedNestedDetails(String replacement) throws Exception {
        var card = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.readTree(CARD);
        mapper.readTree(replacement).fields().forEachRemaining(entry -> card.set(entry.getKey(), entry.getValue()));
        when(client.generateResponse(any())).thenReturn(completion(card.toString(), "stop"));
        expectBadGateway();
    }

    @Test
    void doesNotReturnSuccessWhenPersistenceFails() throws Exception {
        when(client.generateResponse(any())).thenReturn(completion(CARD, "stop"));
        when(repository.save(any(VtMeaning.class)))
                .thenThrow(new org.springframework.dao.DataAccessResourceFailureException("Database unavailable"));
        jakarta.servlet.ServletException exception = assertThrows(jakarta.servlet.ServletException.class,
                () -> mvc.perform(post("/api/vt/word-cards")
                        .contentType(MediaType.APPLICATION_JSON).content(INPUT)));
        assertInstanceOf(org.springframework.dao.DataAccessResourceFailureException.class, exception.getCause());
    }

    private void expectBadGateway() throws Exception {
        mvc.perform(post("/api/vt/word-cards").contentType(MediaType.APPLICATION_JSON).content(INPUT))
                .andExpect(status().isBadGateway());
        verifyNoInteractions(repository);
    }

    private ResponseEntity<String> completion(String card, String finishReason) throws Exception {
        return ResponseEntity.ok(mapper.writeValueAsString(Map.of("choices", java.util.List.of(Map.of(
                "finish_reason", finishReason, "message", Map.of("content", card))))));
    }
}
