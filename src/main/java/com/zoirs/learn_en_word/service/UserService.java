package com.zoirs.learn_en_word.service;

import com.google.common.base.MoreObjects;
import com.zoirs.learn_en_word.entity.SubscriptionPaymentType;
import com.zoirs.learn_en_word.entity.User;
import com.zoirs.learn_en_word.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Transactional
    public User getOrCreateUser(String email, String id) {
        if (StringUtils.isNotEmpty(email)) {
            User user = userRepository.findByEmail(email);
            if (user != null) {
                return user;
            }
        }
        Optional<User> userO = userRepository.findById(id);
        if (userO.isPresent()) {
            return userO.get();
        }
        User newUser = new User();
        if (!StringUtils.isEmpty(id)) {
            newUser.setId(id);
        }
        newUser.setEmail(email);
        newUser.setUsername(MoreObjects.firstNonNull(email, id));
        return userRepository.save(newUser);
    }

    public User get(String email, String id) {
        if (email == null && id == null) {
            return null;
        }
        if (email == null) {
            return userRepository.findById(id).orElse(null);
        }

        User user;
        if (email != null && id != null) {
            user = userRepository.findByEmailAndId(email, id);
            if (user != null) {
                return user;
            }
        }
        if (email != null) {
            user = userRepository.findByEmail(email);
            if (user != null) {
                return user;
            }
        }
        return null;
    }

    @Transactional
    public User updateEmailById(String id, String email) {
        User user = userRepository.findById(id).orElse(null);
        String normalizedEmail = StringUtils.trimToNull(email);
        if (user == null || normalizedEmail == null || normalizedEmail.equals(user.getEmail())) {
            return user;
        }
        User emailOwner = userRepository.findByEmail(normalizedEmail);
        if (emailOwner != null && !id.equals(emailOwner.getId())) {
            log.warn("Cannot update email for user {}: email belongs to another user", id);
            return user;
        }
        user.setEmail(normalizedEmail);
        userRepository.save(user);
        return user;
    }

    @Transactional
    public User createOrUpdatePaymentType(String email, String id, SubscriptionPaymentType paymentType) {
        User user = null;
        if (StringUtils.isNotEmpty(id)) {
            user = userRepository.findById(id).orElse(null);
        }
        if (user == null && StringUtils.isNotEmpty(email)) {
            user = userRepository.findByEmail(email);
        }
        if (user != null) {
            log.info("User {} {}, updating payment type {}", email, id, paymentType);
            user.setPaymentType(paymentType);
            return userRepository.save(user);
        }
        log.info("Impossible case, User not found, creating new user {} {}, payment {}", email, id, paymentType);
        User newUser = new User();
        newUser.setEmail(email);
        if (!StringUtils.isEmpty(id)) {
            newUser.setId(id);
        }
        newUser.setUsername(MoreObjects.firstNonNull(email, id));
        newUser.setPaymentType(paymentType);
        return userRepository.save(newUser);

    }

    @Transactional
    public void initUser(String id, String fireBaseToken, Integer timezoneOffset, int dailyNotifications) {
        initUser(id, fireBaseToken, timezoneOffset, dailyNotifications, null, null, null);
    }

    @Transactional
    public void initUser(String id, String fireBaseToken, Integer timezoneOffset, int dailyNotifications,
                         String languageLearning, String languageNative, String languageLevel) {
        OffsetDateTime sessionStartedAt = OffsetDateTime.now(ZoneOffset.UTC);
        User user = userRepository.findById(id).orElseGet(() -> {
            User newUser = new User();
            newUser.setId(id);
            newUser.setUsername(id);
            newUser.setFirebaseToken(fireBaseToken);
            return newUser;
        });
        if (StringUtils.isNotEmpty(fireBaseToken)) {
            user.setFirebaseToken(fireBaseToken);
        }
        if (timezoneOffset != null) {
            user.setTimezoneOffset(timezoneOffset);
        }
        if (StringUtils.isNotBlank(languageLearning)) {
            user.setLanguageLearning(languageLearning);
        }
        if (StringUtils.isNotBlank(languageNative)) {
            user.setLanguageNative(languageNative);
        }
        if (StringUtils.isNotBlank(languageLevel)) {
            user.setLanguageLevel(languageLevel);
        }
        user.setDailyNotifications(dailyNotifications);
        user.setLastSessionAt(sessionStartedAt);
        userRepository.save(user);
        log.info("User {} session initialized", id);
    }

    public void updateUserWords(String userId, Set<Integer> knownWords, Set<Integer> learningWords, Set<Integer> newWords) {
        Optional<User> userO = userRepository.findById(userId);
        if (userO.isPresent()) {
            log.info("User id present");
            User user = userO.get();
            user.setKnownWords(new HashSet<>(knownWords));
            user.setLearningWords(new HashSet<>(learningWords));
            user.setNewWords(new HashSet<>(newWords));
            userRepository.save(user);
        }
    }
}
