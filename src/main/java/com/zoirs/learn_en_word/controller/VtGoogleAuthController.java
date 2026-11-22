package com.zoirs.learn_en_word.controller;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.zoirs.learn_en_word.client.VtGoogleOAuthClient;
import com.zoirs.learn_en_word.req.VtUserCreateReq;
import com.zoirs.learn_en_word.req.VtUserCreateResponse;
import com.zoirs.learn_en_word.service.VtUserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/vt/auth/google")
@RequiredArgsConstructor
public class VtGoogleAuthController {

    private final VtGoogleOAuthClient google;
    private final VtUserService users;

    @GetMapping("/config")
    public ClientConfig config() {
        return new ClientConfig(google.clientId());
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<VtUserCreateResponse> signIn(
            @RequestHeader(name = HttpHeaders.ORIGIN, defaultValue = "") String origin,
            @RequestHeader(name = "X-Requested-With", defaultValue = "") String requestedWith,
            @Valid @RequestBody SignInRequest request) {
        if (!"XMLHttpRequest".equalsIgnoreCase(requestedWith)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Google login requires a popup request");
        }
        var identity = google.exchange(request.code(), origin);
        var profile = new VtUserCreateReq(request.nativeLanguage(), request.learningLanguage(),
                request.learningLanguageLevel(), identity.email(), "web");
        try {
            var account = users.createOrLoginGoogle(identity.subject(), profile);
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(account);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Account changed during sign-in. Try again.");
        }
    }

    public record ClientConfig(@JsonProperty("client_id") String clientId) {
    }

    public record SignInRequest(
            @NotBlank @Size(max = 2048) String code,
            @JsonProperty("native_language") @Size(max = 255) String nativeLanguage,
            @JsonProperty("learning_language") @Size(max = 255) String learningLanguage,
            @JsonProperty("learning_language_level") @Size(max = 255) String learningLanguageLevel) {
    }
}
