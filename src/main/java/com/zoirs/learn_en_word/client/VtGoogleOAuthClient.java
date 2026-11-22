package com.zoirs.learn_en_word.client;

import com.google.api.client.auth.oauth2.TokenResponseException;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeTokenRequest;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.List;

@Component
@Slf4j
public class VtGoogleOAuthClient {

    private static final String TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token";
    private static final int TIMEOUT_MS = 5_000;

    private final String clientId;
    private final String clientSecret;
    private final String origin;
    private final HttpTransport transport;
    private final JsonFactory jsonFactory = GsonFactory.getDefaultInstance();
    private final GoogleIdTokenVerifier verifier;

    @Autowired
    public VtGoogleOAuthClient(
            @Value("${spring.security.oauth2.client.registration.google.client-id:}") String clientId,
            @Value("${spring.security.oauth2.client.registration.google.client-secret:}") String clientSecret,
            @Value("${vt.google.origin:https://vocab-trainer.app}") String origin) {
        this(clientId, clientSecret, origin, new NetHttpTransport());
    }

    VtGoogleOAuthClient(String clientId, String clientSecret, String origin, HttpTransport transport) {
        this.clientId = clientId.strip();
        this.clientSecret = clientSecret.strip();
        this.origin = origin.strip();
        this.transport = transport;
        this.verifier = new GoogleIdTokenVerifier.Builder(transport, jsonFactory)
                .setAudience(List.of(this.clientId))
                .build();
    }

    public String clientId() {
        if (clientId.isEmpty() || clientSecret.isEmpty() || origin.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Google login is not configured");
        }
        return clientId;
    }

    public GoogleIdentity exchange(String code, String requestOrigin) {
        if (!origin.equals(requestOrigin)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Unexpected Google login origin");
        }
        String configuredClientId = clientId();
        GoogleIdToken token;
        try {
            String idToken = new GoogleAuthorizationCodeTokenRequest(
                    transport, jsonFactory, TOKEN_ENDPOINT, configuredClientId, clientSecret, code, origin)
                    .setRequestInitializer(request -> request.setConnectTimeout(TIMEOUT_MS)
                            .setReadTimeout(TIMEOUT_MS)
                            .setFollowRedirects(false)
                            .setLoggingEnabled(false))
                    .execute()
                    .getIdToken();
            token = StringUtils.hasText(idToken) ? verifier.verify(idToken) : null;
        } catch (TokenResponseException e) {
            if (e.getDetails() != null && "invalid_grant".equals(e.getDetails().getError())) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired Google code");
            }
            log.warn("Google code exchange failed: status={}", e.getStatusCode());
            throw exchangeFailed();
        } catch (IOException | GeneralSecurityException | IllegalArgumentException e) {
            log.warn("Google sign-in request failed: exception={}", e.getClass().getSimpleName());
            throw exchangeFailed();
        }
        if (token == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Google identity could not be verified");
        }
        return requireGoogleMailbox(token.getPayload());
    }

    static GoogleIdentity requireGoogleMailbox(GoogleIdToken.Payload claims) {
        String subject = claims.getSubject();
        String email = claims.getEmail();
        if (!StringUtils.hasText(subject) || subject.length() > 255
                || !StringUtils.hasText(email) || email.length() > 255
                || email.lastIndexOf('@') <= 0 || !Boolean.TRUE.equals(claims.getEmailVerified())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "A verified Google email is required");
        }
        String domain = email.substring(email.lastIndexOf('@') + 1);
        if (!"gmail.com".equalsIgnoreCase(domain) && !StringUtils.hasText(claims.getHostedDomain())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Use email verification for this address");
        }
        return new GoogleIdentity(subject, email);
    }

    private static ResponseStatusException exchangeFailed() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to complete Google sign-in");
    }

    public record GoogleIdentity(String subject, String email) {
    }
}
