package com.tccseed.tcc_seed.service.notificacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tccseed.tcc_seed.repository.DestinatarioDeEmail;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import java.lang.reflect.Method;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.annotation.Scheduled;

@ExtendWith(MockitoExtension.class)
class LembreteDiarioServiceTest {
  @Mock EstudanteRepository estudanteRepository;
  @Mock NotificacaoEmailService emailService;

  private LembreteDiarioService service;

  @BeforeEach
  void setUp() {
    Clock clock =
        Clock.fixed(Instant.parse("2026-12-18T02:30:00Z"), ZoneId.of("America/Sao_Paulo"));
    service = new LembreteDiarioService(estudanteRepository, emailService, clock);
  }

  @Test
  void procuraQuemNaoRegistrouNoDiaDeBrasiliaEEnviaParaCadaUm() {
    when(emailService.enderecoDoApp("/app/estudante/registro"))
        .thenReturn("https://app.example.test/app/estudante/registro");
    when(estudanteRepository.findSemRegistroNoDiaComLembrete(LocalDate.of(2026, 12, 17)))
        .thenReturn(
            List.of(
                new DestinatarioDeEmail("ana@example.test", "Ana Clara Souza"),
                new DestinatarioDeEmail("bia@example.test", "Bia")));
    when(emailService.enviar(anyString(), any())).thenReturn(true, false);

    service.lembrarQuemNaoRegistrou();

    ArgumentCaptor<ModeloDeEmail> modelo = ArgumentCaptor.forClass(ModeloDeEmail.class);
    verify(emailService).enviar(eq("ana@example.test"), modelo.capture());
    verify(emailService).enviar(eq("bia@example.test"), any());
    assertEquals("Olá, Ana!", modelo.getValue().titulo());
    assertEquals("https://app.example.test/app/estudante/registro", modelo.getValue().linkDoBotao());
    assertTrue(modelo.getValue().rodape().contains("Lembrete diário por e-mail"));
  }

  @Test
  void semEstudantesPendentesNaoEnviaNada() {
    when(estudanteRepository.findSemRegistroNoDiaComLembrete(any())).thenReturn(List.of());

    service.lembrarQuemNaoRegistrou();

    verify(emailService, never()).enviar(anyString(), any());
  }

  @Test
  void rodaAoMeioDiaNoHorarioDeBrasilia() throws Exception {
    Method metodo = LembreteDiarioService.class.getMethod("lembrarQuemNaoRegistrou");
    Scheduled agenda = metodo.getAnnotation(Scheduled.class);

    assertEquals("${app.lembrete-diario.cron:0 0 12 * * *}", agenda.cron());
    assertEquals("America/Sao_Paulo", agenda.zone());
  }
}
