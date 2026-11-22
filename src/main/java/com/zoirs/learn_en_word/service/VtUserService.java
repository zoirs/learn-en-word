package com.zoirs.learn_en_word.service;

import com.zoirs.learn_en_word.entity.VtUser;
import com.zoirs.learn_en_word.repository.VtUserRepository;
import com.zoirs.learn_en_word.req.VtUserCreateReq;
import com.zoirs.learn_en_word.req.VtUserCreateResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class VtUserService {

    private static final SecureRandom TOKEN_RANDOM = new SecureRandom();

    private final VtUserRepository vtUserRepository;

    @Transactional
    public VtUserCreateResponse create(VtUserCreateReq request) {
        return saveWithNewToken(newUser(request));
    }

    @Transactional
    public VtUserCreateResponse createOrLoginVerifiedEmail(String email, VtUserCreateReq profile) {
        VtUser user = vtUserRepository.findByVerifiedEmail(email).orElseGet(() -> newVerifiedUser(email, profile));
        return saveWithNewToken(user);
    }

    @Transactional
    public VtUserCreateResponse createOrLoginGoogle(String subject, VtUserCreateReq profile) {
        VtUser user = vtUserRepository.findByGoogleSubject(subject).orElseGet(() -> {
            String email = normalizeEmail(profile.email());
            VtUser matchingUser = vtUserRepository.findByVerifiedEmail(email)
                    .orElseGet(() -> newVerifiedUser(email, profile));
            if (matchingUser.getGoogleSubject() != null && !subject.equals(matchingUser.getGoogleSubject())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Account is linked to another Google identity");
            }
            matchingUser.setGoogleSubject(subject);
            return matchingUser;
        });
        return saveWithNewToken(user);
    }

    static String normalizeEmail(String email) {
        int domainStart = email.lastIndexOf('@') + 1;
        return email.substring(0, domainStart) + email.substring(domainStart).toLowerCase(Locale.ROOT);
    }

    @Transactional(readOnly = true)
    public Optional<VtUser> findVerifiedUserByToken(String token) {
        return vtUserRepository.findByTokenHashAndVerifiedEmailIsNotNull(hashToken(token));
    }

    private VtUser newVerifiedUser(String email, VtUserCreateReq profile) {
        if (!StringUtils.hasText(profile.nativeLanguage()) || !StringUtils.hasText(profile.learningLanguage())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Native and learning languages are required for registration");
        }
        VtUser user = newUser(profile);
        user.setEmail(email);
        user.setVerifiedEmail(email);
        return user;
    }

    private VtUser newUser(VtUserCreateReq request) {
        VtUser user = new VtUser();
        user.setNativeLanguage(request.nativeLanguage());
        user.setLearningLanguage(request.learningLanguage());
        user.setLearningLanguageLevel(request.learningLanguageLevel());
        user.setEmail(request.email());
        user.setExtensionVersion(request.extensionVersion());
        return user;
    }

    private VtUserCreateResponse saveWithNewToken(VtUser user) {
        byte[] tokenBytes = new byte[32];
        TOKEN_RANDOM.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        user.setTokenHash(hashToken(token));
        VtUser savedUser = vtUserRepository.save(user);
        return new VtUserCreateResponse(savedUser.getId(), token);
    }

    private String hashToken(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }
}
