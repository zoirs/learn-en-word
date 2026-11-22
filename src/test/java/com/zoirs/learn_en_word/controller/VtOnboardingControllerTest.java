package com.zoirs.learn_en_word.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zoirs.learn_en_word.service.VtOnboardingTextService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class VtOnboardingControllerTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private MockMvc mvc;

    @BeforeEach
    void setUp() throws Exception {
        mvc = MockMvcBuilders.standaloneSetup(
                new VtOnboardingController(new VtOnboardingTextService(mapper))).build();
    }

    @ParameterizedTest
    @ValueSource(strings = {"en", "de", "es", "fr", "ru", "ja", "ko"})
    void returnsTenOrderedDifficultyTextsForEachLanguage(String language) throws Exception {
        var response = mvc.perform(get("/api/vt/onboarding/texts").param("language", language))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn().getResponse();
        var texts = mapper.readTree(response.getContentAsString(StandardCharsets.UTF_8));
        assertEquals(10, texts.size());
        var keys = texts.fieldNames();
        for (int level = 0; level < 10; level++) {
            assertEquals(String.valueOf(level), keys.next());
            assertFalse(texts.path(String.valueOf(level)).asText().isBlank());
        }
        assertFalse(keys.hasNext());
    }

    @Test
    void preservesUnicodeAndNormalizesLanguageCode() throws Exception {
        var response = mvc.perform(get("/api/vt/onboarding/texts").param("language", " RU "))
                .andExpect(status().isOk()).andReturn().getResponse();
        var texts = mapper.readTree(response.getContentAsString(StandardCharsets.UTF_8));
        assertEquals("Меня зовут Анна. Я живу в маленьком городе у реки. Каждое утро я иду в магазин. "
                + "Там я покупаю свежий хлеб и чай. Сегодня на улице холодно. Мой сосед ждёт меня у двери. "
                + "Мы идём домой вместе. На кухне мы пьём чай, едим хлеб с маслом и говорим о погоде.",
                texts.path("0").asText());
    }

    @ParameterizedTest
    @ValueSource(strings = {"it", "", "   ", "en-US"})
    void rejectsUnsupportedOrBlankLanguage(String language) throws Exception {
        mvc.perform(get("/api/vt/onboarding/texts").param("language", language))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requiresLanguageParameter() throws Exception {
        mvc.perform(get("/api/vt/onboarding/texts"))
                .andExpect(status().isBadRequest());
    }
}
