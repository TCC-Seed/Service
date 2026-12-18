package com.tccseed.tcc_seed.service.notificacao;

import com.tccseed.tcc_seed.repository.DestinatarioDeEmail;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.FuncionarioRepository;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.password-reset", name = "email-enabled", havingValue = "true")
public class AvisoDeEventoService {

  private static final Logger LOGGER = LoggerFactory.getLogger(AvisoDeEventoService.class);
  private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
  private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
  private static final int MAXIMO_DA_DESCRICAO = 500;
  static final String CALENDARIO_DO_ESTUDANTE = "/app/estudante/calendario";
  static final String EVENTOS_DO_FUNCIONARIO = "/app/funcionario/eventos";

  private final EstudanteRepository estudanteRepository;
  private final FuncionarioRepository funcionarioRepository;
  private final NotificacaoEmailService emailService;

  @Async("passwordResetExecutor")
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void aoCriarEvento(EventoCriado evento) {
    int enviados = 0;
    int total = 0;
    ModeloDeEmail paraEstudante = modelo(evento, CALENDARIO_DO_ESTUDANTE);
    for (DestinatarioDeEmail destinatario :
        estudanteRepository.findDestinatariosByIesIds(evento.iesIds())) {
      total++;
      enviados += emailService.enviar(destinatario.email(), paraEstudante) ? 1 : 0;
    }
    ModeloDeEmail paraFuncionario = modelo(evento, EVENTOS_DO_FUNCIONARIO);
    for (DestinatarioDeEmail destinatario :
        funcionarioRepository.findDestinatariosByIesIds(evento.iesIds(), evento.autorId())) {
      total++;
      enviados += emailService.enviar(destinatario.email(), paraFuncionario) ? 1 : 0;
    }
    LOGGER.info("Aviso de evento: {} de {} e-mails enviados.", enviados, total);
  }

  ModeloDeEmail modelo(EventoCriado evento, String caminho) {
    List<String> paragrafos = new ArrayList<>();
    paragrafos.add(quando(evento));
    if (evento.link() != null && !evento.link().isBlank()) {
      paragrafos.add("Link: " + evento.link().strip());
    }
    if (evento.descricao() != null && !evento.descricao().isBlank()) {
      String descricao = evento.descricao().strip();
      paragrafos.add(
          descricao.length() > MAXIMO_DA_DESCRICAO
              ? descricao.substring(0, MAXIMO_DA_DESCRICAO).strip() + "…"
              : descricao);
    }
    return new ModeloDeEmail(
        "Novo evento: " + evento.titulo(),
        "Evento da " + evento.nomeIes(),
        evento.titulo(),
        paragrafos,
        "Ver no calendário",
        emailService.enderecoDoApp(caminho),
        "Você recebeu este aviso porque faz parte da "
            + evento.nomeIes()
            + " no Seed. Por favor, não responda a este e-mail.");
  }

  static String quando(EventoCriado evento) {
    StringBuilder quando = new StringBuilder("Quando: ").append(evento.dataInicio().format(DIA));
    if (evento.horaInicio() != null) {
      quando.append(", às ").append(evento.horaInicio().format(HORA));
    }
    if (evento.dataFim() != null && !evento.dataFim().equals(evento.dataInicio())) {
      quando.append(", até ").append(evento.dataFim().format(DIA));
    }
    return quando.toString();
  }
}
