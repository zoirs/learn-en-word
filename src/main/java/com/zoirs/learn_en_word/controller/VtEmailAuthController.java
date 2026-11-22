package com.zoirs.learn_en_word.controller;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.zoirs.learn_en_word.req.VtUserCreateReq;
import com.zoirs.learn_en_word.req.VtUserCreateResponse;
import com.zoirs.learn_en_word.service.VtEmailAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/vt/auth/email")
@RequiredArgsConstructor
public class VtEmailAuthController {

    private final VtEmailAuthService auth;

    @PostMapping("/start")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void start(@Valid @RequestBody StartRequest request, HttpServletRequest httpRequest) {
        auth.sendCode(request.email(), httpRequest.getRemoteAddr());
    }

    @PostMapping("/verify")
    public ResponseEntity<VtUserCreateResponse> verify(@Valid @RequestBody VerifyRequest request) {
        var profile = new VtUserCreateReq(request.nativeLanguage(), request.learningLanguage(),
                request.learningLanguageLevel(), request.email(), "web");
        try {
            var account = auth.verifyCode(request.email(), request.code(), profile)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired code"));
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(account);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Account changed during sign-in. Try again.");
        }
    }

    public record StartRequest(@NotBlank @Email @Size(max = 255) String email) {
    }

    public record VerifyRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Pattern(regexp = "[0-9]{6}") String code,
            @JsonProperty("native_language") @Size(max = 255) String nativeLanguage,
            @JsonProperty("learning_language") @Size(max = 255) String learningLanguage,
            @JsonProperty("learning_language_level") @Size(max = 255) String learningLanguageLevel) {
    }
}
