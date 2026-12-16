package com.tccseed.tcc_seed.controller.formulariopersonalizado.dto;

import com.tccseed.tcc_seed.domain.enums.TipoPergunta;

public record PerguntaFormularioResponse(Long id, String enunciado, TipoPergunta tipo) {
  public PerguntaFormularioResponse(Long id, String enunciado) {
    this(id, enunciado, TipoPergunta.TEXTO);
  }
}
