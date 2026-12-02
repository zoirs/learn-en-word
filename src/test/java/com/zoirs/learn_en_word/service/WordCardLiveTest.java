package com.zoirs.learn_en_word.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zoirs.learn_en_word.client.ChatGPTClient;
import com.zoirs.learn_en_word.config.ChatGPTConfig;
import com.zoirs.learn_en_word.dto.wordcard.ResolveWordCardRequest;
import com.zoirs.learn_en_word.entity.VtMeaning;
import com.zoirs.learn_en_word.repository.VtMeaningRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@EnabledIfSystemProperty(named = "wordcard.live", matches = "true")
@SpringJUnitConfig(ChatGPTConfig.class)
@TestPropertySource(properties = "openai.api.key=${OPENAI_API_KEY}")
class WordCardLiveTest {

    @Autowired
    private ChatGPTClient chatGPTClient;

    private WordCardService service;

    @BeforeEach
    void setUp() {
        VtMeaningRepository repository = mock(VtMeaningRepository.class);
        when(repository.save(any(VtMeaning.class))).thenAnswer(invocation -> invocation.getArgument(0));
        service = new WordCardService(chatGPTClient, null, new ObjectMapper(), repository, null);
    }

    @Test
    void leavesPrefixEmptyWhenTheMarkerBelongsToTheTranslation() {
        var card = service.resolveCard(new ResolveWordCardRequest(
                "выключал",
                "was turning off",
                "Брат заметил его, когда выключал свет, и принёс Лене.",
                "ru",
                "en"
        ));

        assertEquals("", card.getPrefix());
    }

    @Test
    void returnsPrefixWhenTheMarkerBelongsToTheLemma() {
        var card = service.resolveCard(new ResolveWordCardRequest(
                "running",
                "бежит",
                "She is running in the park.",
                "en",
                "ru"
        ));

        assertEquals("to", card.getPrefix());
    }

    @ParameterizedTest(name = "{0}: prefix for {1}")
    @CsvSource(textBlock = """
            de, Hund, Der Hund schläft., the dog, der
            es, perro, El perro duerme., the dog, el
            fr, chien, Le chien dort., the dog, le
            ja, 犬, 犬が寝ている。, the dog, ''
            ko, 개, 개가 자고 있다., the dog, ''
            """)
    void followsTheLearningLanguageConventionForNouns(
            String languageLearning, String word, String context, String translation, String prefix
    ) {
        var card = service.resolveCard(new ResolveWordCardRequest(
                word, translation, context, languageLearning, "en"
        ));

        assertEquals(prefix, card.getPrefix());
    }
}
