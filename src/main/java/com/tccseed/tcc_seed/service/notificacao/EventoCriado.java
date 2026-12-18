package com.tccseed.tcc_seed.service.notificacao;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record EventoCriado(
    Long autorId,
    List<Long> iesIds,
    String nomeIes,
    String titulo,
    LocalDate dataInicio,
    LocalTime horaInicio,
    LocalDate dataFim,
    String link,
    String descricao) {
  public EventoCriado {
    iesIds = List.copyOf(iesIds);
  }
}
