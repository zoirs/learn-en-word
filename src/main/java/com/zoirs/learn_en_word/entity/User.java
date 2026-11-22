package com.zoirs.learn_en_word.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.*;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.Type;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Entity
@DynamicUpdate
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {
    @Id
    private String id;
    
    @Column(unique = true, nullable = false)
    private String username;

    @Column(unique = true)
    private String email;

    private String firebaseToken;

    private Integer timezoneOffset;
    private Integer dailyNotifications;

    @Column(name = "language_learning")
    private String languageLearning;

    @Column(name = "language_native")
    private String languageNative;

    @Column(name = "language_level")
    private String languageLevel;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now(ZoneOffset.UTC);

    @Column(name = "last_session_at")
    private OffsetDateTime lastSessionAt;

    @Column(name = "last_subscription_offer_notification_at")
    private OffsetDateTime lastSubscriptionOfferNotificationAt;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "integer[]")
    private Set<Integer> knownWords;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "integer[]")
    private Set<Integer> learningWords;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "integer[]")
    private Set<Integer> newWords;

    @Column
    private SubscriptionPaymentType paymentType;

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = java.util.UUID.randomUUID().toString();
        }
    }
}
