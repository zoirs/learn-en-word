package com.zoirs.learn_en_word.controller;

import com.zoirs.learn_en_word.client.ResendClient;
import com.zoirs.learn_en_word.entity.VtEmailCode;
import com.zoirs.learn_en_word.entity.VtUser;
import com.zoirs.learn_en_word.repository.VtEmailCodeRepository;
import com.zoirs.learn_en_word.repository.VtUserRepository;
import com.zoirs.learn_en_word.req.VtUserCreateReq;
import com.zoirs.learn_en_word.service.VtEmailAuthService;
import com.zoirs.learn_en_word.service.VtUserService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class VtEmailAuthControllerTest {

    private static final String EMAIL = "user@example.com";
    private static final String PATH = "/api/vt/auth/email";

    private final VtEmailCodeRepository codes = mock(VtEmailCodeRepository.class);
    private final VtUserRepository users = mock(VtUserRepository.class);
    private final ResendClient resend = mock(ResendClient.class);
    private final VtUserService userService = new VtUserService(users);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new VtAuthController(userService),
            new VtEmailAuthController(
                    new VtEmailAuthService(codes, userService, resend, "test-secret-for-email-verification")))
            .build();

    @Test
    void verifiesOnlyTheMailedCodeAndRejectsReplay() throws Exception {
        var challenge = new VtEmailCode();
        when(codes.issue(eq(EMAIL), anyString(), any(), any(), anyInt(), any())).thenAnswer(call -> {
            challenge.setCodeHash(call.getArgument(1));
            challenge.setExpiresAt(call.getArgument(3));
            challenge.setAttemptsLeft(call.getArgument(4));
            return 1;
        });
        when(codes.findForVerification(EMAIL)).thenReturn(Optional.of(challenge));
        UUID userId = UUID.randomUUID();
        when(users.save(any(VtUser.class))).thenAnswer(call -> {
            VtUser user = call.getArgument(0);
            assertEquals(EMAIL, user.getVerifiedEmail());
            user.setId(userId);
            return user;
        });

        mvc.perform(post(PATH + "/start").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@EXAMPLE.com\"}"))
                .andExpect(status().isNoContent());
        var mailedCode = ArgumentCaptor.forClass(String.class);
        verify(resend).sendVerificationCode(eq(EMAIL), mailedCode.capture(), eq(Duration.ofMinutes(10)));
        assertNotEquals(mailedCode.getValue(), challenge.getCodeHash());

        String wrongCode = mailedCode.getValue().equals("012345") ? "654321" : "012345";
        submitCode(wrongCode).andExpect(status().isBadRequest());
        assertEquals(4, challenge.getAttemptsLeft());
        verifyNoInteractions(users);

        submitCode(mailedCode.getValue())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.token").isString());
        submitCode(mailedCode.getValue()).andExpect(status().isBadRequest());
        verify(users, times(1)).save(any(VtUser.class));
    }

    @Test
    void skipsMailWhenTheAddressIsOnCooldown() throws Exception {
        mvc.perform(post(PATH + "/start").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\"}"))
                .andExpect(status().isTooManyRequests());
        verifyNoInteractions(resend);
    }

    @Test
    void returnsTheProfileForTheCurrentTokenAndRejectsTheReplacedToken() throws Exception {
        var user = new VtUser();
        user.setId(UUID.randomUUID());
        user.setVerifiedEmail(EMAIL);
        user.setNativeLanguage("ru");
        user.setLearningLanguage("en");
        user.setLearningLanguageLevel("B1");
        when(users.findByVerifiedEmail(EMAIL)).thenReturn(Optional.of(user));
        when(users.save(user)).thenReturn(user);
        when(users.findByTokenHashAndVerifiedEmailIsNotNull(anyString())).thenAnswer(call ->
                Optional.of(user).filter(account -> account.getTokenHash().equals(call.getArgument(0))));
        var profile = new VtUserCreateReq(null, null, null, EMAIL, "web");
        String oldToken = userService.createOrLoginVerifiedEmail(EMAIL, profile).token();
        String currentToken = userService.createOrLoginVerifiedEmail(EMAIL, profile).token();

        mvc.perform(get("/api/vt/auth/me").header(HttpHeaders.AUTHORIZATION, "bearer " + currentToken))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.id").value(user.getId().toString()))
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.native_language").value("ru"))
                .andExpect(jsonPath("$.learning_language").value("en"))
                .andExpect(jsonPath("$.learning_language_level").value("B1"))
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(jsonPath("$.tokenHash").doesNotExist());
        mvc.perform(get("/api/vt/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + oldToken))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
    }

    @Test
    void rejectsMissingAndMalformedCredentials() throws Exception {
        mvc.perform(get("/api/vt/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/vt/auth/me").header(HttpHeaders.AUTHORIZATION, "Basic credentials"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(users);
    }

    private ResultActions submitCode(String code) throws Exception {
        return mvc.perform(post(PATH + "/verify").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"user@example.com","code":"%s","native_language":"ru","learning_language":"en"}
                        """.formatted(code)));
    }
}
