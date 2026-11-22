package com.zoirs.learn_en_word.controller;

import com.zoirs.learn_en_word.entity.User;
import com.zoirs.learn_en_word.repository.UserRepository;
import com.zoirs.learn_en_word.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class InitControllerTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        InitController controller = new InitController();
        ReflectionTestUtils.setField(controller, "userService", userService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void initWithLanguagesStoresThemForNewUser() throws Exception {
        when(userRepository.findById("user-1")).thenReturn(Optional.empty());

        init("""
                {"userId":"user-1","languageLearning":"en","languageNative":"ru","languageLevel":"B1"}
                """);

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertEquals("en", savedUser.getValue().getLanguageLearning());
        assertEquals("ru", savedUser.getValue().getLanguageNative());
        assertEquals("B1", savedUser.getValue().getLanguageLevel());
    }

    @Test
    void initFromOldClientPreservesSavedLanguages() throws Exception {
        User user = existingUserWithLanguages();

        init("""
                {"userId":"user-1","fireBaseToken":"firebase-token","timezoneOffset":120}
                """);

        verify(userRepository).save(user);
        assertEquals("en", user.getLanguageLearning());
        assertEquals("ru", user.getLanguageNative());
        assertEquals("B1", user.getLanguageLevel());
        assertEquals("firebase-token", user.getFirebaseToken());
        assertEquals(120, user.getTimezoneOffset());
        assertEquals(5, user.getDailyNotifications());
    }

    @Test
    void initUpdatesOnlyNonBlankLanguageFields() throws Exception {
        User user = existingUserWithLanguages();

        init("""
                {"userId":"user-1","languageLearning":null,"languageNative":" ","languageLevel":"B2"}
                """);

        verify(userRepository).save(user);
        assertEquals("en", user.getLanguageLearning());
        assertEquals("ru", user.getLanguageNative());
        assertEquals("B2", user.getLanguageLevel());
    }

    private User existingUserWithLanguages() {
        User user = new User();
        user.setId("user-1");
        user.setLanguageLearning("en");
        user.setLanguageNative("ru");
        user.setLanguageLevel("B1");
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        return user;
    }

    private void init(String json) throws Exception {
        mockMvc.perform(post("/api/session/init").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));
    }
}
