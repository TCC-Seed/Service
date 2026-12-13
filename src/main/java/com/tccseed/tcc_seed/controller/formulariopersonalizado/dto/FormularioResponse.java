package com.tccseed.tcc_seed.controller.formulariopersonalizado.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record FormularioResponse(
    Long id,
    String titulo,
    List<PerguntaFormularioResponse> perguntas,
    LocalDate prazo,
    LocalDateTime encerradoEm,
    boolean aceitaRespostas) {
  public FormularioResponse {
    perguntas = List.copyOf(perguntas);
  }

  public FormularioResponse(Long id, String titulo, List<PerguntaFormularioResponse> perguntas) {
    this(id, titulo, perguntas, null, null, true);
  }
}
