package com.tccseed.tcc_seed.repository;

import com.tccseed.tcc_seed.domain.entity.PasswordResetToken;
import com.tccseed.tcc_seed.domain.entity.Usuario;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

  Optional<PasswordResetToken> findByTokenHash(String tokenHash);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select token from PasswordResetToken token where token.tokenHash = :tokenHash")
  Optional<PasswordResetToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

  @Modifying
  @Query(
      "update PasswordResetToken token set token.usedAt = :now "
          + "where token.usuario = :usuario and token.usedAt is null and token.expiresAt > :now")
  int invalidateActiveForUser(@Param("usuario") Usuario usuario, @Param("now") Instant now);

  @Modifying
  @Query(
      "delete from PasswordResetToken token where token.expiresAt < :now "
          + "or token.usedAt < :usedBefore")
  int deleteExpiredOrOldUsed(
      @Param("now") Instant now, @Param("usedBefore") Instant usedBefore);
}
