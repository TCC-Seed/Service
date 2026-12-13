package com.tccseed.tcc_seed.repository;

import com.tccseed.tcc_seed.domain.entity.ImagemPublicacao;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ImagemPublicacaoRepository extends JpaRepository<ImagemPublicacao, Long> {
  @Override
  <T extends ImagemPublicacao> T save(T entity);

  @Override
  Optional<ImagemPublicacao> findById(Long id);

  @Query(
      "select i.idPublicacao as idPublicacao, i.atualizadaEm as atualizadaEm "
          + "from ImagemPublicacao i where i.idPublicacao in :ids")
  List<ImagemPublicacaoVersaoProjection> findVersoesPorPublicacoes(
      @Param("ids") Collection<Long> ids);

  @Override
  void deleteById(Long id);
}
