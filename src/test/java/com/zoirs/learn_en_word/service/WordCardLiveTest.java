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
}
