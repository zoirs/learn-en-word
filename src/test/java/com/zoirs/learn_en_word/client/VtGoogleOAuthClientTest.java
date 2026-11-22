package com.zoirs.learn_en_word.client;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.testing.http.MockHttpTransport;
import com.google.api.client.testing.http.MockLowLevelHttpRequest;
import com.google.api.client.testing.http.MockLowLevelHttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VtGoogleOAuthClientTest {

    private static final String ORIGIN = "https://vocab-trainer.app";

    @Test
    void exchangesTheCodeUsingTheConfiguredCredentialsAndPopupOrigin() throws Exception {
        var request = new MockLowLevelHttpRequest().setResponse(new MockLowLevelHttpResponse()
                .setStatusCode(400).setContentType("application/json").setContent("{\"error\":\"invalid_grant\"}"));
        var transport = new MockHttpTransport() {
            @Override
            public MockLowLevelHttpRequest buildRequest(String method, String url) {
                assertEquals("POST", method);
                return request.setUrl(url);
            }
        };
        var client = new VtGoogleOAuthClient("test-client-id", "test-client-secret", ORIGIN, transport);

        var failure = assertThrows(ResponseStatusException.class, () -> client.exchange("test-code", ORIGIN));
        assertEquals(HttpStatus.UNAUTHORIZED, failure.getStatusCode());
        assertEquals("https://oauth2.googleapis.com/token", request.getUrl());
        String form = URLDecoder.decode(request.getContentAsString(), StandardCharsets.UTF_8);
        assertTrue(form.contains("grant_type=authorization_code"));
        assertTrue(form.contains("client_id=test-client-id"));
        assertTrue(form.contains("client_secret=test-client-secret"));
        assertTrue(form.contains("code=test-code"));
        assertTrue(form.contains("redirect_uri=" + ORIGIN));
    }

    @Test
    void rejectsARequestFromADifferentOrigin() {
        var client = new VtGoogleOAuthClient("test-client-id", "test-client-secret", ORIGIN, new MockHttpTransport());
        var failure = assertThrows(ResponseStatusException.class,
                () -> client.exchange("test-code", "https://other.example"));
        assertEquals(HttpStatus.FORBIDDEN, failure.getStatusCode());
    }

    @Test
    void usesOnlyVerifiedGoogleManagedAddresses() {
        var claims = new GoogleIdToken.Payload().setSubject("google-user").setEmail("person@example.com")
                .setEmailVerified(true);
        assertThrows(ResponseStatusException.class, () -> VtGoogleOAuthClient.requireGoogleMailbox(claims));
        claims.setHostedDomain("example.com");
        assertEquals("google-user", VtGoogleOAuthClient.requireGoogleMailbox(claims).subject());
        claims.setHostedDomain(null).setEmail("person@gmail.com");
        assertEquals("person@gmail.com", VtGoogleOAuthClient.requireGoogleMailbox(claims).email());
        claims.setEmailVerified(false);
        assertThrows(ResponseStatusException.class, () -> VtGoogleOAuthClient.requireGoogleMailbox(claims));
    }
}
