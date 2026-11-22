package com.zoirs.learn_en_word.controller;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.zoirs.learn_en_word.service.VtUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/vt/auth")
@RequiredArgsConstructor
public class VtAuthController {

    private static final Pattern BEARER_TOKEN = Pattern.compile("(?i:Bearer) +([A-Za-z0-9_-]{43})");

    private final VtUserService users;

    @GetMapping("/me")
    public ResponseEntity<Profile> me(@RequestHeader(name = HttpHeaders.AUTHORIZATION, defaultValue = "")
                                      String authorization) {
        var bearer = BEARER_TOKEN.matcher(authorization);
        if (!bearer.matches()) {
            return unauthorized();
        }
        return users.findVerifiedUserByToken(bearer.group(1))
                .map(user -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(
                        new Profile(user.getId(), user.getVerifiedEmail(), user.getNativeLanguage(),
                                user.getLearningLanguage(), user.getLearningLanguageLevel())))
                .orElseGet(VtAuthController::unauthorized);
    }

    private static ResponseEntity<Profile> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .cacheControl(CacheControl.noStore())
                .build();
    }

    public record Profile(
            UUID id,
            String email,
            @JsonProperty("native_language") String nativeLanguage,
            @JsonProperty("learning_language") String learningLanguage,
            @JsonProperty("learning_language_level") String learningLanguageLevel) {
    }
}
