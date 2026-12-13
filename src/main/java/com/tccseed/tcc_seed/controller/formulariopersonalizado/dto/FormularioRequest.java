package com.tccseed.tcc_seed.controller.formulariopersonalizado.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@SuppressWarnings("PMD.ReturnEmptyCollectionRatherThanNull")
public record FormularioRequest(
    @NotBlank @Size(max = 100) String titulo,
    @Valid @NotEmpty List<PerguntaFormularioRequest> perguntas,
    @Schema(
            description =
                "Opcional. Último dia (AAAA-MM-DD, horário de Brasília) em que o formulário aceita"
                    + " respostas. Não pode ser uma data passada, a não ser que já fosse o prazo"
                    + " salvo. Ausente ou nulo: sem prazo.",
            example = "2026-12-20")
        LocalDate prazo) {
  public FormularioRequest {
    perguntas = perguntas == null ? null : Collections.unmodifiableList(new ArrayList<>(perguntas));
  }

  public FormularioRequest(String titulo, List<PerguntaFormularioRequest> perguntas) {
    this(titulo, perguntas, null);
  }
}
