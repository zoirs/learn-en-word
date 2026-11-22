package com.zoirs.learn_en_word.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringJUnitWebConfig(WebConfigCorsTest.TestConfiguration.class)
@TestExecutionListeners(DependencyInjectionTestExecutionListener.class)
class WebConfigCorsTest {
    private static final String EXTENSION = "chrome-extension://idibikhkglpnegakkeipjmoecpagkgge";

    @Autowired
    private WebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void allowsExtensionPreflight() throws Exception {
        mvc.perform(options("/api/vt/word-cards")
                        .header("Origin", EXTENSION)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", EXTENSION))
                .andExpect(header().string("Access-Control-Allow-Headers", "content-type"));
    }

    @Test
    void allowsExtensionPost() throws Exception {
        mvc.perform(post("/api/vt/word-cards").header("Origin", EXTENSION))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", EXTENSION));
    }

    @Test
    void allowsEmailAuthPreflightFromWebsite() throws Exception {
        String origin = "https://vocab-trainer.app";
        mvc.perform(options("/api/vt/auth/email/start")
                        .header("Origin", origin)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", origin));
    }

    @Test
    void allowsProfilePreflightWithAuthorizationFromWebsite() throws Exception {
        String origin = "https://vocab-trainer.app";
        mvc.perform(options("/api/vt/auth/me")
                        .header("Origin", origin)
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", origin))
                .andExpect(header().string("Access-Control-Allow-Headers", "authorization"));
    }

    @Test
    void allowsGooglePopupPreflightFromWebsite() throws Exception {
        String origin = "https://vocab-trainer.app";
        mvc.perform(options("/api/vt/auth/google")
                        .header("Origin", origin)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type,x-requested-with"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", origin))
                .andExpect(header().string("Access-Control-Allow-Headers", "content-type, x-requested-with"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/other", "/api/vt/word-cards/child"})
    void rejectsExtensionOnOtherPaths(String path) throws Exception {
        mvc.perform(options(path).header("Origin", EXTENSION)
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"chrome-extension://other-extension", "https://untrusted.example"})
    void rejectsUnlistedOrigins(String origin) throws Exception {
        mvc.perform(options("/api/vt/word-cards").header("Origin", origin)
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/vt/word-cards", "/api/other"})
    void preservesLocalhostAccess(String path) throws Exception {
        mvc.perform(options(path).header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Configuration
    @EnableWebMvc
    @Import({WebConfig.class, TestController.class})
    static class TestConfiguration {
    }

    @RestController
    static class TestController {
        @GetMapping("/api/vt/auth/me")
        String me() {
            return "ok";
        }

        @PostMapping({"/api/vt/word-cards", "/api/other", "/api/vt/word-cards/child",
                "/api/vt/auth/email/start", "/api/vt/auth/google"})
        String post() {
            return "ok";
        }
    }
}
