package com.tccseed.tcc_seed.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
    name = "formulario_base",
    indexes = {
      @Index(name = "idx_formulario_base_id_estudante", columnList = "id_estudante"),
      @Index(name = "idx_formulario_base_data_preenchimento", columnList = "data_preenchimento")
    })
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
public class FormularioBase {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(
      name = "id_estudante",
      nullable = false,
      foreignKey = @ForeignKey(name = "fk_formulario_base_estudante"))
  private Estudante estudante;

  @Column(name = "data_preenchimento", nullable = false)
  private LocalDate dataPreenchimento;

  @Column(columnDefinition = "text")
  private String anotacao;

  @Column(name = "secao_autoconhecimento", nullable = false)
  @JdbcTypeCode(SqlTypes.SMALLINT)
  private Integer secaoAutoconhecimento;

  @Column(name = "secao_hidratacao", nullable = false)
  @JdbcTypeCode(SqlTypes.SMALLINT)
  private Integer secaoHidratacao;

  @Column(name = "secao_exercicios", nullable = false)
  @JdbcTypeCode(SqlTypes.SMALLINT)
  private Integer secaoExercicios;

  @Column(name = "secao_alimentacao", nullable = false)
  @JdbcTypeCode(SqlTypes.SMALLINT)
  private Integer secaoAlimentacao;

  @Column(name = "secao_academia", nullable = false)
  @JdbcTypeCode(SqlTypes.SMALLINT)
  private Integer secaoAcademia;

  @Column(name = "secao_mental", nullable = false)
  @JdbcTypeCode(SqlTypes.SMALLINT)
  private Integer secaoMental;

  @Column(name = "secao_trabalho", nullable = false)
  @JdbcTypeCode(SqlTypes.SMALLINT)
  private Integer secaoTrabalho;

  @Column(name = "secao_social", nullable = false)
  @JdbcTypeCode(SqlTypes.SMALLINT)
  private Integer secaoSocial;

  @Column(name = "secao_sono", nullable = false)
  @JdbcTypeCode(SqlTypes.SMALLINT)
  private Integer secaoSono;

  @Column(name = "secao_lazer", nullable = false)
  @JdbcTypeCode(SqlTypes.SMALLINT)
  private Integer secaoLazer;

  @Column(name = "secao_cultura", nullable = false)
  @JdbcTypeCode(SqlTypes.SMALLINT)
  private Integer secaoCultura;

  @Column(name = "secao_financeiro", nullable = false)
  @JdbcTypeCode(SqlTypes.SMALLINT)
  private Integer secaoFinanceiro;

  @Column(name = "secao_amoroso", nullable = false)
  @JdbcTypeCode(SqlTypes.SMALLINT)
  private Integer secaoAmoroso;

  @Column(name = "secao_acess", nullable = false)
  @JdbcTypeCode(SqlTypes.SMALLINT)
  private Integer secaoAcess;
}
