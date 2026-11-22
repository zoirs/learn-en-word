package com.zoirs.learn_en_word.client;

import com.zoirs.learn_en_word.dto.wordcard.WordCardRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class DeepLClientTest {

    private static final String API_URL = "https://deepl.example/v2/translate";
    private static final WordCardRequest INPUT =
            new WordCardRequest("Bank", "Ich sitze auf einer Bank.", "de-DE", "en");

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    @Test
    void translatesWordAndContextInOneRequest() {
        server.expect(requestTo(API_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "DeepL-Auth-Key test-key"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {"text":["Bank","Ich sitze auf einer Bank."],"context":"Ich sitze auf einer Bank.",
                         "source_lang":"DE","target_lang":"EN-US"}
                        """))
                .andRespond(withSuccess("""
                        {"translations":[{"text":"bench"},{"text":"I am sitting on a bench."}]}
                        """, MediaType.APPLICATION_JSON));

        var client = new DeepLClient("test-key", API_URL, builder);
        assertEquals(new DeepLClient.Translations("bench", "I am sitting on a bench."), client.translate(INPUT));
        server.verify();
    }

    @Test
    void rejectsAnIncompleteTranslationResponse() {
        server.expect(requestTo(API_URL)).andRespond(withSuccess("""
                {"translations":[{"text":"bench"}]}
                """, MediaType.APPLICATION_JSON));

        var client = new DeepLClient("test-key", API_URL, builder);
        var error = assertThrows(ResponseStatusException.class, () -> client.translate(INPUT));
        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        server.verify();
    }

    @Test
    void reportsMissingApiKey() {
        var client = new DeepLClient("", API_URL, builder);
        var error = assertThrows(ResponseStatusException.class, () -> client.translate(INPUT));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
    }
}
