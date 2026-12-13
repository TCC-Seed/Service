package com.tccseed.tcc_seed.controller.formulariopersonalizado.dto;

import com.tccseed.tcc_seed.domain.entity.FormularioPersonalizado;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record FormularioResumoResponse(
    Long id,
    String titulo,
    long quantidadePerguntas,
    String statusResposta,
    LocalDate prazo,
    LocalDateTime encerradoEm,
    boolean aceitaRespostas) {
  public FormularioResumoResponse(Long id, String titulo, long quantidadePerguntas) {
    this(id, titulo, quantidadePerguntas, "nao_respondido", null, null, true);
  }

  public FormularioResumoResponse(
      Long id, String titulo, long quantidadePerguntas, String statusResposta) {
    this(id, titulo, quantidadePerguntas, statusResposta, null, null, true);
  }

  public FormularioResumoResponse(
      Long id,
      String titulo,
      long quantidadePerguntas,
      LocalDate prazo,
      LocalDateTime encerradoEm) {
    this(id, titulo, quantidadePerguntas, "nao_respondido", prazo, encerradoEm, true);
  }

  public FormularioResumoResponse noDia(String situacao, LocalDate hoje) {
    return new FormularioResumoResponse(
        id,
        titulo,
        quantidadePerguntas,
        situacao,
        prazo,
        encerradoEm,
        FormularioPersonalizado.aceitaRespostas(prazo, encerradoEm, hoje));
  }
}
