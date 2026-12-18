package com.tccseed.tcc_seed.domain.entity;

import com.tccseed.tcc_seed.domain.enums.Genero;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnTransformer;

@Entity
@Table(name = "estudante", indexes = @Index(name = "idx_estudante_id_ies", columnList = "id_ies"))
@PrimaryKeyJoinColumn(name = "id")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class Estudante extends Usuario {

  @Column(nullable = false, length = 200)
  private String nome;

  @Column(nullable = false, unique = true, length = 30)
  private String matricula;

  @Column(nullable = false)
  private LocalDate nascimento;

  @ColumnTransformer(write = "?::genero")
  @Column(columnDefinition = "genero")
  private Genero genero;

  @Column(name = "pais_origem", nullable = false, length = 50)
  private String paisOrigem;

  @Column(name = "lembrete_diario", nullable = false)
  private boolean lembreteDiario = true;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(
      name = "id_ies",
      nullable = false,
      updatable = false,
      foreignKey = @ForeignKey(name = "fk_estudante_ies"))
  @EqualsAndHashCode.Exclude
  private Ies ies;
}
