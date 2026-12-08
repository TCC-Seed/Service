package com.tccseed.tcc_seed.repository;

import com.tccseed.tcc_seed.domain.entity.Usuario;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

  Optional<Usuario> findByToken(UUID token);

  Optional<Usuario> findByUsername(String username);

  Optional<Usuario> findByEmailIgnoreCase(String email);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select usuario from Usuario usuario where lower(usuario.email) = lower(:email)")
  Optional<Usuario> findByEmailIgnoreCaseForUpdate(@Param("email") String email);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select usuario from Usuario usuario where usuario.id = :id")
  Optional<Usuario> findByIdForUpdate(@Param("id") Long id);

  boolean existsByEmailIgnoreCase(String email);

  boolean existsByUsername(String username);

  boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

  boolean existsByUsernameAndIdNot(String username, Long id);
}
