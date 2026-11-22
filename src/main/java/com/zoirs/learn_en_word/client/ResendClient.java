package com.zoirs.learn_en_word.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class ResendClient {

    private static final String API_URL = "https://api.resend.com/emails";
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final RestClient client;
    private final String apiKey;

    @Autowired
    public ResendClient(@Value("${resend.api.key:}") String apiKey) {
        this(apiKey, RestClient.builder().requestFactory(requestFactory()));
    }

    ResendClient(String apiKey, RestClient.Builder builder) {
        this.apiKey = apiKey.strip();
        this.client = builder.build();
    }

    public void sendVerificationCode(String email, String code, Duration lifetime) {
        if (apiKey.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Email delivery is not configured");
        }

        try {
            client.post()
                    .uri(API_URL)
                    .headers(headers -> headers.setBearerAuth(apiKey))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "from", "Vocab Trainer <no-reply@vocab-trainer.app>",
                            "to", List.of(email),
                            "subject", "Your Vocab Trainer code",
                            "text", "Your Vocab Trainer code is " + code + ". It expires in "
                                    + lifetime.toMinutes() + " minutes."))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            log.warn("Resend rejected verification email: status={}", e.getStatusCode().value());
            throw deliveryFailed();
        } catch (RestClientException e) {
            log.warn("Resend verification email request failed: exception={}", e.getClass().getSimpleName());
            throw deliveryFailed();
        }
    }

    private static SimpleClientHttpRequestFactory requestFactory() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(TIMEOUT);
        factory.setReadTimeout(TIMEOUT);
        return factory;
    }

    private static ResponseStatusException deliveryFailed() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to send verification email");
    }
}
