package com.tccseed.tcc_seed.controller.evento.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tccseed.tcc_seed.domain.entity.Evento;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record EventoResponse(
    Long id,
    String titulo,
    LocalDate dataInicio,
    @Schema(type = "string", format = "HH:mm", example = "19:30") @JsonFormat(pattern = "HH:mm")
        LocalTime horaInicio,
    LocalDate dataFim,
    String link,
    String descricao,
    List<String> categorias,
    List<Long> iesIds) {

  public EventoResponse {
    categorias = categorias == null ? List.of() : List.copyOf(categorias);
    iesIds = iesIds == null ? List.of() : List.copyOf(iesIds);
  }

  public static EventoResponse from(Evento evento) {
    return new EventoResponse(
        evento.getId(),
        evento.getTitulo(),
        evento.getDataInicio(),
        evento.getHoraInicio(),
        evento.getDataFim(),
        evento.getLink(),
        evento.getDescricao(),
        evento.getCategorias().stream().sorted().toList(),
        evento.getIes().stream().map(ies -> ies.getId()).sorted().toList());
  }
}
