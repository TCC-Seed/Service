package com.tccseed.tcc_seed.controller.evento.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@SuppressWarnings("PMD.ReturnEmptyCollectionRatherThanNull")
public record EventoAtualizacaoRequest(
    @NotBlank @Size(max = 200) String titulo,
    @NotNull LocalDate dataInicio,
    @Schema(type = "string", format = "HH:mm", example = "19:30") @JsonFormat(pattern = "HH:mm")
        LocalTime horaInicio,
    LocalDate dataFim,
    String link,
    String descricao,
    @NotNull List<@NotBlank @Size(max = 100) String> categorias,
    @NotEmpty List<@NotNull Long> iesIds) {

  public EventoAtualizacaoRequest {
    categorias =
        categorias == null ? null : Collections.unmodifiableList(new ArrayList<>(categorias));
    iesIds = iesIds == null ? null : Collections.unmodifiableList(new ArrayList<>(iesIds));
  }
}
