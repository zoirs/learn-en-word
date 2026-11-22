package com.zoirs.learn_en_word.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.UUID;

@Entity
@Table(name = "vt_users", uniqueConstraints = {
        @UniqueConstraint(name = "uk_vt_users_verified_email", columnNames = "verified_email"),
        @UniqueConstraint(name = "uk_vt_users_google_subject", columnNames = "google_subject")
})
@Data
@NoArgsConstructor
public class VtUser {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "native_language", nullable = false)
    private String nativeLanguage;

    @Column(name = "learning_language", nullable = false)
    private String learningLanguage;

    @Column(name = "learning_language_level")
    private String learningLanguageLevel;

    @Column(name = "email")
    private String email;

    @Column(name = "verified_email")
    private String verifiedEmail;

    @Column(name = "google_subject")
    private String googleSubject;

    @Column(name = "extension_version", nullable = false)
    private String extensionVersion;

    // Nullable for users registered before token generation was introduced.
    @Column(name = "token_hash", length = 64, unique = true)
    @ToString.Exclude
    private String tokenHash;
}
