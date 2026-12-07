package com.tccseed.tcc_seed.controller.formulariobase.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(
    name = "FormularioBaseAvaliacoes",
    description =
        "Somente os campos de avaliação selecionados são incluídos; cada valor varia de 1 a 5.")
public class FormularioBaseAvaliacoesResponse {
  private Long id;
  private LocalDate dataPreenchimento;
  private Integer secaoAutoconhecimento;
  private Integer secaoHidratacao;
  private Integer secaoExercicios;
  private Integer secaoAlimentacao;
  private Integer secaoAcademia;
  private Integer secaoMental;
  private Integer secaoTrabalho;
  private Integer secaoSocial;
  private Integer secaoSono;
  private Integer secaoLazer;
  private Integer secaoCultura;
  private Integer secaoFinanceiro;
  private Integer secaoAmoroso;
  private Integer secaoAcess;

  public FormularioBaseAvaliacoesResponse(Long id, LocalDate dataPreenchimento) {
    this.id = id;
    this.dataPreenchimento = dataPreenchimento;
  }
}
