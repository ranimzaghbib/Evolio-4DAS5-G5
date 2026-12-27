package tn.esprit.userservice.Repositories;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import tn.esprit.userservice.Entities.PasswordResetToken;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    boolean existsByEmailAndCreatedAtAfter(String email, Instant since);

    @Transactional
    @Modifying
    @Query("delete from PasswordResetToken t where t.email = :email")
    void deleteByEmail(String email);

    @Transactional
    @Modifying
    @Query("delete from PasswordResetToken t where t.expiresAt < :now")
    void deleteExpired(Instant now);
}
