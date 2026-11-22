package com.zoirs.learn_en_word.controller;

import com.zoirs.learn_en_word.service.VtContextTrainingTextService;
import com.zoirs.learn_en_word.service.VtContextTrainingTextService.TrainingText;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/vt/context-training")
@RequiredArgsConstructor
public class VtContextTrainingController {

    private final VtContextTrainingTextService textService;

    @GetMapping("/texts")
    @Operation(summary = "Get three texts for word search in context",
            description = "Returns lower, requested and higher levels in that order. "
                    + "Neighboring levels are bounded by 0 and 9. Empty levels return a null text.")
    public List<TrainingText> getTexts(
            @RequestParam("userId") String userId,
            @RequestParam("languageLearning") String languageLearning,
            @RequestParam("languageLevel") int languageLevel) {
        return textService.getTexts(languageLearning, languageLevel);
    }
}
