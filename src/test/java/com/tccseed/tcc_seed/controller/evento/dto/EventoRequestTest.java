package com.tccseed.tcc_seed.controller.evento.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class EventoRequestTest {
  private static ValidatorFactory validatorFactory;
  private static Validator validator;
  private final JsonMapper mapper = JsonMapper.builder().build();

  @BeforeAll
  static void prepararValidador() {
    validatorFactory = Validation.buildDefaultValidatorFactory();
    validator = validatorFactory.getValidator();
  }

  @AfterAll
  static void fecharValidador() {
    validatorFactory.close();
  }

  @Test
  void aceitaTituloDeAte200CaracteresESemHorario() {
    assertTrue(validator.validate(criacao("a".repeat(200), null)).isEmpty());
    assertTrue(validator.validate(atualizacao("Feira")).isEmpty());
  }

  @Test
  void rejeitaTituloAusenteEmBrancoOuLongo() {
    assertFalse(validator.validate(criacao(null, null)).isEmpty());
    assertFalse(validator.validate(criacao("   ", null)).isEmpty());
    assertFalse(validator.validate(criacao("a".repeat(201), null)).isEmpty());
    assertFalse(validator.validate(atualizacao(" ")).isEmpty());
  }

  @Test
  void horarioTrafegaComoHoraEMinuto() throws Exception {
    EventoCriacaoRequest lido =
        mapper.readValue(
            "{\"titulo\":\"Feira\",\"dataInicio\":\"2026-12-10\",\"horaInicio\":\"19:30\","
                + "\"categorias\":[\"Sono e descanso\"]}",
            EventoCriacaoRequest.class);
    assertEquals(LocalTime.of(19, 30), lido.horaInicio());

    EventoResponse resposta =
        new EventoResponse(
            1L, "Feira", LocalDate.of(2026, 12, 10), LocalTime.of(9, 5), null, null, null, List.of(), List.of());
    String json = mapper.writeValueAsString(resposta);
    assertTrue(json.contains("\"horaInicio\":\"09:05\""), json);
    assertTrue(json.contains("\"titulo\":\"Feira\""), json);
  }

  private EventoCriacaoRequest criacao(String titulo, LocalTime hora) {
    return new EventoCriacaoRequest(
        titulo, LocalDate.of(2026, 12, 10), hora, null, null, "Descrição", List.of("Sono"));
  }

  private EventoAtualizacaoRequest atualizacao(String titulo) {
    return new EventoAtualizacaoRequest(
        titulo, LocalDate.of(2026, 12, 10), null, null, null, "Descrição", List.of("Sono"), List.of(1L));
  }
}
