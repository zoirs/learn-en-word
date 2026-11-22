package com.zoirs.learn_en_word.req;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VtUserCreateReq(
        @JsonProperty("native_language") @NotBlank @Size(max = 255) String nativeLanguage,
        @JsonProperty("learning_language") @NotBlank @Size(max = 255) String learningLanguage,
        @JsonProperty("learning_language_level") @Size(max = 255) String learningLanguageLevel,
        @Email @Size(max = 255) String email,
        @JsonProperty("extension_version") @NotBlank @Size(max = 255) String extensionVersion
) {
}
