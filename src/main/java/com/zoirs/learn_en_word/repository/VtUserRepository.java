package com.zoirs.learn_en_word.repository;

import com.zoirs.learn_en_word.entity.VtUser;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;
import java.util.UUID;

public interface VtUserRepository extends JpaRepository<VtUser, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<VtUser> findByVerifiedEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<VtUser> findByGoogleSubject(String googleSubject);

    Optional<VtUser> findByTokenHashAndVerifiedEmailIsNotNull(String tokenHash);
}
