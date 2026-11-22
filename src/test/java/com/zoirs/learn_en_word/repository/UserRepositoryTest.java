package com.zoirs.learn_en_word.repository;

import com.zoirs.learn_en_word.LearnEnWordApplication;
import com.zoirs.learn_en_word.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.ActiveProfiles;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@ContextConfiguration(classes = LearnEnWordApplication.class)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void findRecentlyActiveFallsBackToLastSessionWhenCreatedAtIsNull() {
        OffsetDateTime activeSince = OffsetDateTime.of(2026, 7, 19, 12, 0, 0, 0, ZoneOffset.UTC);
        Set<String> testedUserIds = Set.of("recently-created", "recent-session", "old-created");

        userRepository.saveAll(List.of(
                user("recently-created", activeSince.plusDays(1), null),
                user("recent-session", null, activeSince.plusDays(1)),
                user("old-created", activeSince.minusDays(1), activeSince.plusDays(1))
        ));

        List<String> candidateIds = userRepository.findRecentlyActive(activeSince).stream()
                .map(User::getId)
                .filter(testedUserIds::contains)
                .sorted()
                .toList();

        assertEquals(List.of("recent-session", "recently-created"), candidateIds);
    }

    private User user(String id, OffsetDateTime createdAt, OffsetDateTime lastSessionAt) {
        User user = new User();
        user.setId(id);
        user.setUsername(id);
        user.setCreatedAt(createdAt);
        user.setLastSessionAt(lastSessionAt);
        return user;
    }
}
