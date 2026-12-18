package com.tccseed.tcc_seed.repository;

import com.tccseed.tcc_seed.domain.entity.Funcionario;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FuncionarioRepository extends JpaRepository<Funcionario, Long> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select f from Funcionario f where f.token = :token")
  Optional<Funcionario> findByTokenForUpdate(@Param("token") UUID token);

  @Query(
      "select new com.tccseed.tcc_seed.repository.DestinatarioDeEmail(f.email, f.nome) from Funcionario f"
          + " where f.ies.id in :iesIds and f.id <> :autorId order by f.id")
  List<DestinatarioDeEmail> findDestinatariosByIesIds(
      @Param("iesIds") Collection<Long> iesIds, @Param("autorId") Long autorId);

  @Query("select f.ies.id from Funcionario f where f.token = :token")
  Optional<Long> findIesIdByToken(@Param("token") UUID token);

  Optional<Funcionario> findByToken(UUID token);

  @Query("select f from Funcionario f join fetch f.ies where f.token = :token")
  Optional<Funcionario> findComIesByToken(@Param("token") UUID token);

  long countByIesId(Long iesId);

  List<Funcionario> findByIesId(Long iesId);

  Page<Funcionario> findByIesId(Long iesId, Pageable pageable);
}
