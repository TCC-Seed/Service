package com.tccseed.tcc_seed.repository;

import com.tccseed.tcc_seed.domain.entity.Estudante;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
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

public interface EstudanteRepository extends JpaRepository<Estudante, Long> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select e from Estudante e where e.token = :token")
  Optional<Estudante> findByTokenForUpdate(@Param("token") UUID token);

  List<Estudante> findByIesId(Long iesId);

  Page<Estudante> findByIesId(Long iesId, Pageable pageable);

  @Query("select e.email from Estudante e where e.ies.id = :iesId")
  Page<String> findEmailsByIesId(@Param("iesId") Long iesId, Pageable pageable);

  @Query(
      "select new com.tccseed.tcc_seed.repository.DestinatarioDeEmail(e.email, e.nome) from Estudante e"
          + " where e.lembreteDiario = true and not exists (select 1 from FormularioBase f"
          + " where f.estudante = e and f.dataPreenchimento = :dia) order by e.id")
  List<DestinatarioDeEmail> findSemRegistroNoDiaComLembrete(@Param("dia") LocalDate dia);

  @Query(
      "select new com.tccseed.tcc_seed.repository.DestinatarioDeEmail(e.email, e.nome) from Estudante e"
          + " where e.ies.id in :iesIds order by e.id")
  List<DestinatarioDeEmail> findDestinatariosByIesIds(@Param("iesIds") Collection<Long> iesIds);

  @Query("select e.ies.id from Estudante e where e.token = :token")
  Optional<Long> findIesIdByToken(@Param("token") UUID token);

  @Query("select e.id from Estudante e where e.token = :token")
  Optional<Long> findIdByToken(@Param("token") UUID token);

  boolean existsByMatricula(String matricula);

  boolean existsByMatriculaAndIdNot(String matricula, Long id);

  long countByIesId(Long iesId);

  Optional<Estudante> findByToken(java.util.UUID token);
}
