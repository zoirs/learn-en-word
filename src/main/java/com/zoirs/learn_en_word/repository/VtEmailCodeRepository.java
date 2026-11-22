package com.zoirs.learn_en_word.repository;

import com.zoirs.learn_en_word.entity.VtEmailCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

public interface VtEmailCodeRepository extends JpaRepository<VtEmailCode, String> {

    @Transactional
    @Modifying
    @Query(value = """
            INSERT INTO vt_email_codes (email, code_hash, issued_at, expires_at, attempts_left)
            VALUES (:email, :codeHash, :issuedAt, :expiresAt, :attemptsLeft)
            ON CONFLICT (email) DO UPDATE
            SET code_hash = EXCLUDED.code_hash, issued_at = EXCLUDED.issued_at,
                expires_at = EXCLUDED.expires_at, attempts_left = EXCLUDED.attempts_left
            WHERE vt_email_codes.issued_at <= :cooldownCutoff
            """, nativeQuery = true)
    int issue(@Param("email") String email, @Param("codeHash") String codeHash,
              @Param("issuedAt") Instant issuedAt, @Param("expiresAt") Instant expiresAt,
              @Param("attemptsLeft") int attemptsLeft, @Param("cooldownCutoff") Instant cooldownCutoff);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select code from VtEmailCode code where code.email = :email")
    Optional<VtEmailCode> findForVerification(@Param("email") String email);

    @Transactional
    @Modifying
    @Query("delete from VtEmailCode code where code.expiresAt < :cutoff")
    void deleteExpired(@Param("cutoff") Instant cutoff);
}
