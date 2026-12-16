package com.tccseed.tcc_seed.controller.formulariopersonalizado.dto;

import com.tccseed.tcc_seed.domain.enums.TipoPergunta;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record PerguntaFormularioRequest(
    @NotBlank String enunciado,
    @Schema(
            description =
                "Opcional. TEXTO (resposta livre) ou ESCALA (resposta de 1 a 5). Ausente ou nulo:"
                    + " TEXTO.",
            example = "ESCALA")
        TipoPergunta tipo) {
  public PerguntaFormularioRequest {
    tipo = tipo == null ? TipoPergunta.TEXTO : tipo;
  }

  public PerguntaFormularioRequest(String enunciado) {
    this(enunciado, TipoPergunta.TEXTO);
  }
}
