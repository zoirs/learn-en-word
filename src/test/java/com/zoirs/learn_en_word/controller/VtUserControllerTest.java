package com.zoirs.learn_en_word.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.zoirs.learn_en_word.entity.VtUser;
import com.zoirs.learn_en_word.repository.VtUserRepository;
import com.zoirs.learn_en_word.service.VtUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class VtUserControllerTest {

    private static final String INPUT = """
            {"native_language":"ru","learning_language":"en",
             "learning_language_level":"B1","email":"user@example.com","extension_version":"0.1.0"}
            """;

    private final ObjectMapper mapper = new ObjectMapper();
    private VtUserRepository repository;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        repository = mock(VtUserRepository.class);
        mvc = MockMvcBuilders.standaloneSetup(
                new VtUserController(new VtUserService(repository))).build();
    }

    @Test
    void savesAllFieldsAndReturnsPersistedUuid() throws Exception {
        UUID id = UUID.randomUUID();
        when(repository.save(any(VtUser.class))).thenAnswer(invocation -> {
            VtUser user = invocation.getArgument(0);
            assertNull(user.getId());
            user.setId(id);
            return user;
        });

        String responseBody = mvc.perform(post("/api/vt/users").contentType(MediaType.APPLICATION_JSON).content(INPUT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.token").isString())
                .andReturn().getResponse().getContentAsString();

        var response = mapper.readTree(responseBody);
        assertEquals(2, response.size());
        String token = response.path("token").asText();
        assertTrue(token.matches("[A-Za-z0-9_-]{43}"));
        assertEquals(32, Base64.getUrlDecoder().decode(token).length);

        ArgumentCaptor<VtUser> captor = ArgumentCaptor.forClass(VtUser.class);
        verify(repository).save(captor.capture());
        VtUser user = captor.getValue();
        assertEquals("ru", user.getNativeLanguage());
        assertEquals("en", user.getLearningLanguage());
        assertEquals("B1", user.getLearningLanguageLevel());
        assertEquals("user@example.com", user.getEmail());
        assertEquals("0.1.0", user.getExtensionVersion());
        assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8))), user.getTokenHash());
        assertNotEquals(token, user.getTokenHash());
        assertFalse(responseBody.contains(user.getTokenHash()));
    }

    @Test
    void generatesDifferentTokensForRepeatedRegistrations() throws Exception {
        when(repository.save(any(VtUser.class))).thenAnswer(invocation -> {
            VtUser user = invocation.getArgument(0);
            user.setId(UUID.randomUUID());
            return user;
        });

        String first = mvc.perform(post("/api/vt/users")
                        .contentType(MediaType.APPLICATION_JSON).content(INPUT))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String second = mvc.perform(post("/api/vt/users")
                        .contentType(MediaType.APPLICATION_JSON).content(INPUT))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

        assertNotEquals(mapper.readTree(first).path("token").asText(),
                mapper.readTree(second).path("token").asText());
        ArgumentCaptor<VtUser> captor = ArgumentCaptor.forClass(VtUser.class);
        verify(repository, times(2)).save(captor.capture());
        assertNotEquals(captor.getAllValues().get(0).getTokenHash(),
                captor.getAllValues().get(1).getTokenHash());
    }

    @ParameterizedTest
    @ValueSource(strings = {"omitted", "null", "empty"})
    void acceptsOptionalFields(String variant) throws Exception {
        ObjectNode input = (ObjectNode) mapper.readTree(INPUT);
        for (String field : new String[]{"learning_language_level", "email"}) {
            switch (variant) {
                case "omitted" -> input.remove(field);
                case "null" -> input.putNull(field);
                case "empty" -> input.put(field, "");
            }
        }
        when(repository.save(any(VtUser.class))).thenAnswer(invocation -> {
            VtUser user = invocation.getArgument(0);
            user.setId(UUID.randomUUID());
            return user;
        });

        mvc.perform(post("/api/vt/users").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(input)))
                .andExpect(status().isCreated());

        ArgumentCaptor<VtUser> captor = ArgumentCaptor.forClass(VtUser.class);
        verify(repository).save(captor.capture());
        String expected = variant.equals("empty") ? "" : null;
        assertEquals(expected, captor.getValue().getLearningLanguageLevel());
        assertEquals(expected, captor.getValue().getEmail());
    }

    @ParameterizedTest
    @ValueSource(strings = {"native_language", "learning_language", "extension_version"})
    void rejectsMissingNullOrBlankRequiredFields(String field) throws Exception {
        ObjectNode input = (ObjectNode) mapper.readTree(INPUT);
        input.remove(field);
        expectBadRequest(input);
        input.putNull(field);
        expectBadRequest(input);
        input.put(field, "   ");
        expectBadRequest(input);
        verifyNoInteractions(repository);
    }

    @ParameterizedTest
    @ValueSource(strings = {"native_language", "learning_language", "learning_language_level", "email", "extension_version"})
    void rejectsValuesExceedingColumnLength(String field) throws Exception {
        ObjectNode input = (ObjectNode) mapper.readTree(INPUT);
        input.put(field, "a".repeat(256));
        expectBadRequest(input);
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsInvalidEmail() throws Exception {
        ObjectNode input = (ObjectNode) mapper.readTree(INPUT);
        input.put("email", "invalid-email");
        expectBadRequest(input);
        verifyNoInteractions(repository);
    }

    private void expectBadRequest(ObjectNode input) throws Exception {
        mvc.perform(post("/api/vt/users").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(input)))
                .andExpect(status().isBadRequest());
    }
}
