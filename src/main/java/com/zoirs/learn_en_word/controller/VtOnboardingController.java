package com.zoirs.learn_en_word.controller;

import com.zoirs.learn_en_word.service.VtOnboardingTextService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/vt/onboarding")
@RequiredArgsConstructor
@Tag(name = "VT Onboarding", description = "Texts for onboarding level assessment")
public class VtOnboardingController {

    private final VtOnboardingTextService textService;

    @GetMapping("/texts")
    @Operation(summary = "Get assessment texts by language code",
            description = "Returns difficulty indices 0–9 mapped to authored texts, in increasing difficulty. "
                    + "These are product difficulty bands, not certified CEFR assessments. "
                    + "Supported languages: en, de, es, fr, ru, ja, ko. Unsupported languages return HTTP 400.")
    public Map<Integer, String> getTexts(@RequestParam("language") String language) {
        return textService.getTexts(language);
    }
}
