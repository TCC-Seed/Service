package com.tccseed.tcc_seed.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "imagem_publicacao")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "idPublicacao")
public class ImagemPublicacao {
  @Id
  @Column(name = "id_publicacao")
  private Long idPublicacao;

  @Column(nullable = false, length = 20)
  private String tipo;

  @Column(nullable = false, columnDefinition = "bytea")
  private byte[] conteudo;

  @Column(name = "atualizada_em", nullable = false)
  private Instant atualizadaEm;
}
