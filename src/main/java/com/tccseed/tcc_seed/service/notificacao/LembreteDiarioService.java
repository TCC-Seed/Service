package com.tccseed.tcc_seed.service.notificacao;

import com.tccseed.tcc_seed.repository.DestinatarioDeEmail;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.password-reset", name = "email-enabled", havingValue = "true")
public class LembreteDiarioService {

  private static final Logger LOGGER = LoggerFactory.getLogger(LembreteDiarioService.class);
  static final String CAMINHO_DO_REGISTRO = "/app/estudante/registro";

  private final EstudanteRepository estudanteRepository;
  private final NotificacaoEmailService emailService;
  private final Clock clock;

  @Scheduled(cron = "${app.lembrete-diario.cron:0 0 12 * * *}", zone = "America/Sao_Paulo")
  public void lembrarQuemNaoRegistrou() {
    List<DestinatarioDeEmail> destinatarios =
        estudanteRepository.findSemRegistroNoDiaComLembrete(LocalDate.now(clock));
    ModeloDeEmail modelo = null;
    int enviados = 0;
    for (DestinatarioDeEmail destinatario : destinatarios) {
      modelo = modelo(destinatario.nome());
      if (emailService.enviar(destinatario.email(), modelo)) {
        enviados++;
      }
    }
    LOGGER.info("Lembrete diário: {} de {} e-mails enviados.", enviados, destinatarios.size());
  }

  ModeloDeEmail modelo(String nome) {
    return new ModeloDeEmail(
        "Como você está hoje?",
        null,
        "Olá, " + primeiroNome(nome) + "!",
        List.of(
            "Você ainda não fez o registro de hoje no Seed. Leva um minuto: é só escolher uma"
                + " carinha para cada seção."),
        "Fazer o registro",
        emailService.enderecoDoApp(CAMINHO_DO_REGISTRO),
        "Para não receber mais este lembrete, desligue \"Lembrete diário por e-mail\" em Minha"
            + " conta, no Seed. Por favor, não responda a este e-mail.");
  }

  private static String primeiroNome(String nome) {
    String limpo = nome == null ? "" : nome.strip();
    int espaco = limpo.indexOf(' ');
    return espaco < 0 ? limpo : limpo.substring(0, espaco);
  }
}
