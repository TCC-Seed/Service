package com.tccseed.tcc_seed.service.notificacao;

import com.tccseed.tcc_seed.config.PasswordResetProperties;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.password-reset", name = "email-enabled", havingValue = "true")
public class NotificacaoEmailService {

  private static final Logger LOGGER = LoggerFactory.getLogger(NotificacaoEmailService.class);

  private final JavaMailSender mailSender;
  private final PasswordResetProperties properties;

  public boolean enviar(String destinatario, ModeloDeEmail modelo) {
    try {
      MimeMessage message = mailSender.createMimeMessage();
      MimeMessageHelper helper =
          new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
      helper.setFrom(properties.getMailFrom(), properties.getName());
      helper.setTo(destinatario);
      helper.setSubject(modelo.assunto() + " - " + properties.getName());
      helper.setText(modelo.texto(properties.getName()), modelo.html(properties.getName()));
      mailSender.send(message);
      return true;
    } catch (Exception exception) {
      LOGGER.warn(
          "Falha ao enviar \"{}\": {}", modelo.assunto(), exception.getClass().getSimpleName());
      return false;
    }
  }

  public String enderecoDoApp(String caminho) {
    String base = properties.getFrontendUrl();
    int fim = base.length();
    while (fim > 0 && base.charAt(fim - 1) == '/') {
      fim--;
    }
    return base.substring(0, fim) + caminho;
  }
}
