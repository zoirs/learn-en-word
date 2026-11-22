package com.zoirs.learn_en_word.controller;

import com.zoirs.learn_en_word.client.VtGoogleOAuthClient;
import com.zoirs.learn_en_word.client.VtGoogleOAuthClient.GoogleIdentity;
import com.zoirs.learn_en_word.entity.VtUser;
import com.zoirs.learn_en_word.repository.VtUserRepository;
import com.zoirs.learn_en_word.service.VtUserService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class VtGoogleAuthControllerTest {

    private static final String ORIGIN = "https://vocab-trainer.app";
    private static final String PATH = "/api/vt/auth/google";
    private static final String EMAIL = "person@gmail.com";
    private static final String SUBJECT = "google-user";
    private final VtGoogleOAuthClient google = mock(VtGoogleOAuthClient.class);
    private final VtUserRepository users = mock(VtUserRepository.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
            new VtGoogleAuthController(google, new VtUserService(users))).build();

    @Test
    void exposesOnlyThePublicClientId() throws Exception {
        when(google.clientId()).thenReturn("public-id");
        mvc.perform(get(PATH + "/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isMap())
                .andExpect(jsonPath("$.client_id").value("public-id"))
                .andExpect(jsonPath("$.client_secret").doesNotExist());
    }

    @Test
    void linksAnExistingVerifiedEmailAccountAndIssuesAnApplicationToken() throws Exception {
        var user = new VtUser();
        user.setId(UUID.randomUUID());
        user.setVerifiedEmail(EMAIL);
        when(google.exchange("test-code", ORIGIN)).thenReturn(new GoogleIdentity(SUBJECT, EMAIL));
        when(users.findByVerifiedEmail(EMAIL)).thenReturn(Optional.of(user));
        when(users.save(user)).thenReturn(user);

        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"test-code\"}")
                        .header(HttpHeaders.ORIGIN, ORIGIN).header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.id").value(user.getId().toString()))
                .andExpect(jsonPath("$.token").isString());
        assertEquals(SUBJECT, user.getGoogleSubject());
    }

    @Test
    void rejectsLinkingAnotherGoogleSubjectToAnAlreadyLinkedAccount() throws Exception {
        var user = new VtUser();
        user.setVerifiedEmail(EMAIL);
        user.setGoogleSubject("previous-google-user");
        when(google.exchange("test-code", ORIGIN)).thenReturn(new GoogleIdentity(SUBJECT, EMAIL));
        when(users.findByVerifiedEmail(EMAIL)).thenReturn(Optional.of(user));

        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"test-code\"}")
                        .header(HttpHeaders.ORIGIN, ORIGIN).header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isConflict());
        verify(users, never()).save(any());
    }

    @Test
    void rejectsLoginWithoutThePopupHeader() throws Exception {
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"test-code\"}")
                        .header(HttpHeaders.ORIGIN, ORIGIN))
                .andExpect(status().isForbidden());
        verifyNoInteractions(google, users);
    }
}
