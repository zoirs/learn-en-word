package com.zoirs.learn_en_word.service;

import com.zoirs.learn_en_word.client.ResendClient;
import com.zoirs.learn_en_word.repository.VtEmailCodeRepository;
import com.zoirs.learn_en_word.req.VtUserCreateReq;
import com.zoirs.learn_en_word.req.VtUserCreateResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class VtEmailAuthService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Duration CODE_LIFETIME = Duration.ofMinutes(10);
    private static final Duration RESEND_DELAY = Duration.ofMinutes(1);
    private static final Duration IP_WINDOW = Duration.ofMinutes(10);
    private static final int MAX_ATTEMPTS = 5;
    private static final int MAX_REQUESTS_PER_IP = 20;

    private final VtEmailCodeRepository codes;
    private final VtUserService users;
    private final ResendClient resend;
    private final byte[] secret;
    private final Map<String, Integer> requestsByIp = new HashMap<>();
    private Instant ipWindowEndsAt = Instant.EPOCH;

    public VtEmailAuthService(VtEmailCodeRepository codes, VtUserService users, ResendClient resend,
                              @Value("${vt.email.code-secret:}") String secret) {
        this.codes = codes;
        this.users = users;
        this.resend = resend;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    public void sendCode(String email, String ip) {
        String normalizedEmail = VtUserService.normalizeEmail(email);
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        String hash = HexFormat.of().formatHex(codeMac(normalizedEmail, code));
        Instant now = Instant.now();
        checkIpLimit(ip, now);
        int updated = codes.issue(normalizedEmail, hash, now, now.plus(CODE_LIFETIME),
                MAX_ATTEMPTS, now.minus(RESEND_DELAY));
        if (updated == 0) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Wait before requesting another code");
        }
        resend.sendVerificationCode(normalizedEmail, code, CODE_LIFETIME);
    }

    @Transactional
    public Optional<VtUserCreateResponse> verifyCode(String email, String code, VtUserCreateReq profile) {
        String normalizedEmail = VtUserService.normalizeEmail(email);
        byte[] hash = codeMac(normalizedEmail, code);
        var challenge = codes.findForVerification(normalizedEmail).orElse(null);
        if (challenge == null || challenge.getAttemptsLeft() <= 0
                || !challenge.getExpiresAt().isAfter(Instant.now())) {
            return Optional.empty();
        }
        if (!MessageDigest.isEqual(hash, HexFormat.of().parseHex(challenge.getCodeHash()))) {
            challenge.setAttemptsLeft(challenge.getAttemptsLeft() - 1);
            return Optional.empty();
        }

        VtUserCreateResponse account = users.createOrLoginVerifiedEmail(normalizedEmail, profile);
        challenge.setAttemptsLeft(0);
        return Optional.of(account);
    }

    @Scheduled(cron = "0 27 * * * *")
    public void deleteExpiredCodes() {
        codes.deleteExpired(Instant.now());
    }

    private synchronized void checkIpLimit(String ip, Instant now) {
        if (!now.isBefore(ipWindowEndsAt)) {
            requestsByIp.clear();
            ipWindowEndsAt = now.plus(IP_WINDOW);
        }
        int count = requestsByIp.getOrDefault(ip, 0);
        if (count >= MAX_REQUESTS_PER_IP) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many verification requests");
        }
        requestsByIp.put(ip, count + 1);
    }

    private byte[] codeMac(String email, String code) {
        if (secret.length < 32) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Email verification is not configured");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal((email + "\n" + code).getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is unavailable", e);
        }
    }
}
