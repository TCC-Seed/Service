package com.tccseed.tcc_seed.service.notificacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tccseed.tcc_seed.repository.DestinatarioDeEmail;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.FuncionarioRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AvisoDeEventoServiceTest {
  @Mock EstudanteRepository estudanteRepository;
  @Mock FuncionarioRepository funcionarioRepository;
  @Mock NotificacaoEmailService emailService;

  private AvisoDeEventoService service;

  @BeforeEach
  void setUp() {
    service = new AvisoDeEventoService(estudanteRepository, funcionarioRepository, emailService);
  }

  @Test
  void avisaEstudantesEFuncionariosDaIesMenosOAutorCadaUmComSeuLink() {
    when(emailService.enderecoDoApp(anyString()))
        .thenAnswer(invocation -> "https://app.example.test" + invocation.getArgument(0));
    when(estudanteRepository.findDestinatariosByIesIds(List.of(9L)))
        .thenReturn(List.of(new DestinatarioDeEmail("ana@example.test", "Ana")));
    when(funcionarioRepository.findDestinatariosByIesIds(List.of(9L), 5L))
        .thenReturn(List.of(new DestinatarioDeEmail("rui@example.test", "Rui")));

    service.aoCriarEvento(evento(LocalTime.of(19, 30), null, "Traga sua garrafa."));

    ArgumentCaptor<ModeloDeEmail> paraEstudante = ArgumentCaptor.forClass(ModeloDeEmail.class);
    ArgumentCaptor<ModeloDeEmail> paraFuncionario = ArgumentCaptor.forClass(ModeloDeEmail.class);
    verify(emailService).enviar(eq("ana@example.test"), paraEstudante.capture());
    verify(emailService).enviar(eq("rui@example.test"), paraFuncionario.capture());
    ModeloDeEmail modelo = paraEstudante.getValue();
    assertEquals("Novo evento: Roda de conversa", modelo.assunto());
    assertEquals("Evento da UnB", modelo.sobrescrito());
    assertEquals(
        List.of(
            "Quando: 20/12/2026, às 19:30",
            "Link: https://meet.example.test",
            "Traga sua garrafa."),
        modelo.paragrafos());
    assertEquals("https://app.example.test/app/estudante/calendario", modelo.linkDoBotao());
    assertEquals(
        "https://app.example.test/app/funcionario/eventos",
        paraFuncionario.getValue().linkDoBotao());
  }

  @Test
  void quandoMostraOFimSoSeForOutroDia() {
    assertEquals(
        "Quando: 20/12/2026, até 22/12/2026",
        AvisoDeEventoService.quando(evento(null, LocalDate.of(2026, 12, 22), null)));
    assertEquals(
        "Quando: 20/12/2026",
        AvisoDeEventoService.quando(evento(null, LocalDate.of(2026, 12, 20), null)));
  }

  @Test
  void descricaoLongaEhCortada() {
    when(emailService.enderecoDoApp(anyString())).thenReturn("https://x");

    ModeloDeEmail modelo =
        service.modelo(evento(null, null, "a".repeat(800)), "/app/estudante/calendario");

    String descricao = modelo.paragrafos().get(modelo.paragrafos().size() - 1);
    assertEquals(501, descricao.length());
    assertTrue(descricao.endsWith("…"));
  }

  private EventoCriado evento(LocalTime hora, LocalDate fim, String descricao) {
    return new EventoCriado(
        5L,
        List.of(9L),
        "UnB",
        "Roda de conversa",
        LocalDate.of(2026, 12, 20),
        hora,
        fim,
        hora == null ? null : "https://meet.example.test",
        descricao);
  }
}
