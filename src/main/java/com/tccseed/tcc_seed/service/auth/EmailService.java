package com.tccseed.tcc_seed.service.auth;

import com.tccseed.tcc_seed.config.PasswordResetProperties;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.password-reset", name = "email-enabled", havingValue = "true")
public class EmailService {

  private static final Logger LOGGER = LoggerFactory.getLogger(EmailService.class);
  private static final DateTimeFormatter QUANDO =
      DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

  private final JavaMailSender mailSender;
  private final PasswordResetProperties appProperties;

  @Async("passwordResetExecutor")
  public void sendPasswordResetEmail(String to, String link, long validityMinutes) {
    try {
      MimeMessage message = mailSender.createMimeMessage();
      MimeMessageHelper helper =
          new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
      helper.setFrom(appProperties.getMailFrom(), appProperties.getName());
      helper.setTo(to);
      helper.setSubject("Redefinição de senha - " + appProperties.getName());
      helper.setText(plainText(link, validityMinutes), htmlText(link, validityMinutes));
      mailSender.send(message);
    } catch (Exception exception) {
      LOGGER.warn(
          "Falha ao enviar e-mail de redefinição de senha. Causas: {}",
          describeCauses(exception, System.getenv("SMTP_PASS"), link));
    }
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void sendAfterCommit(PasswordResetService.PasswordResetEmailRequested event) {
    sendPasswordResetEmail(event.to(), event.link(), event.validityMinutes());
  }

  @Async("passwordResetExecutor")
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  public void aoAlterarSenha(SenhaAlterada evento) {
    String recuperar = semBarrasFinais(appProperties.getFrontendUrl()) + "/esqueci-a-senha";
    try {
      String quando = evento.quando().format(QUANDO);
      MimeMessage message = mailSender.createMimeMessage();
      MimeMessageHelper helper =
          new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
      helper.setFrom(appProperties.getMailFrom(), appProperties.getName());
      helper.setTo(evento.email());
      helper.setSubject("Sua senha foi alterada - " + appProperties.getName());
      helper.setText(
          senhaAlteradaTexto(evento.nome(), quando, recuperar),
          senhaAlteradaHtml(evento.nome(), quando, recuperar));
      mailSender.send(message);
    } catch (Exception exception) {
      LOGGER.warn(
          "Falha ao enviar o aviso de senha alterada. Causas: {}",
          describeCauses(exception, System.getenv("SMTP_PASS"), recuperar)
              .replace(evento.email(), "[e-mail ocultado]"));
    }
  }

  private String describeCauses(Exception exception, String smtpPassword, String resetLink) {
    var causes = new ArrayList<String>();
    Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
    Throwable cause = exception;
    while (cause != null && visited.add(cause)) {
      String message = cause.getMessage();
      if (message != null && !message.isBlank()) {
        message = message.replace(resetLink, "[link de redefinição ocultado]");
        if (smtpPassword != null && !smtpPassword.isBlank()) {
          message = message.replace(smtpPassword, "[senha SMTP ocultada]");
        }
      }
      causes.add(
          cause.getClass().getSimpleName()
              + (message == null || message.isBlank() ? "" : ": " + message));
      cause = cause.getCause();
    }
    return String.join(" -> ", causes);
  }

  private String semBarrasFinais(String url) {
    int fim = url.length();
    while (fim > 0 && url.charAt(fim - 1) == '/') {
      fim--;
    }
    return url.substring(0, fim);
  }

  private String plainText(String link, long validityMinutes) {
    return "Olá!\n\n"
        + "Recebemos um pedido para redefinir a senha da sua conta no "
        + appProperties.getName()
        + ".\n\n"
        + "Para criar uma nova senha, acesse: "
        + link
        + "\n\nEste link é válido por "
        + validityMinutes
        + " minutos. Se você não pediu a redefinição, ignore este e-mail.\n\n"
        + appProperties.getName();
  }

  private String htmlText(String link, long validityMinutes) {
    String name = escapeHtml(appProperties.getName());
    String safeLink = escapeHtml(link);
    return "<html><body style=\"margin:0;padding:32px 16px;background-color:#f6fbf9;font-family:Arial,sans-serif;color:#171717;line-height:1.6\">"
        + "<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" style=\"max-width:600px;margin:0 auto;background:#ffffff;border:1px solid #dce9e3;border-radius:12px;border-top:6px solid #73c9a8\"><tr><td style=\"padding:28px 32px 32px\">"
        + "<p style=\"margin:0 0 24px;text-align:center;font-family:Georgia,serif;font-size:27px;letter-spacing:3px;color:#173d30\">"
        + name.toUpperCase()
        + "</p><h1 style=\"margin:0 0 12px;font-size:24px;line-height:1.3;color:#171717\">Olá!</h1>"
        + "<p style=\"margin:0 0 22px;font-size:15px\">Recebemos um pedido para redefinir a senha da sua conta no "
        + name
        + ".</p><p style=\"margin:0 0 22px\"><a href=\""
        + safeLink
        + "\" style=\"display:inline-block;padding:13px 24px;background:#73c9a8;color:#102d23;text-decoration:none;font-size:16px;font-weight:bold;border-radius:24px\">Criar nova senha</a></p>"
        + "<p style=\"margin:0 0 10px;font-size:14px;color:#333\">Este link é válido por "
        + validityMinutes
        + " minutos.</p><p style=\"margin:0 0 24px;font-size:14px;color:#555\">Se você não pediu a redefinição, ignore este e-mail.</p>"
        + "<hr style=\"border:0;border-top:1px solid #dce9e3;margin:0 0 14px\"><p style=\"margin:0;font-family:Georgia,serif;font-size:15px;letter-spacing:1px;color:#315d4b\">"
        + name
        + "</p></td></tr></table></body></html>";
  }

  private String senhaAlteradaTexto(String nome, String quando, String recuperar) {
    return "Olá, "
        + nome
        + "!\n\n"
        + "A senha da sua conta no "
        + appProperties.getName()
        + " foi alterada em "
        + quando
        + " (horário de Brasília).\n\n"
        + "Se foi você, não precisa fazer nada. Se não foi, recupere o acesso em: "
        + recuperar
        + "\n\n"
        + appProperties.getName();
  }

  private String senhaAlteradaHtml(String nome, String quando, String recuperar) {
    String name = escapeHtml(appProperties.getName());
    return "<html><body style=\"margin:0;padding:32px 16px;background-color:#f6fbf9;font-family:Arial,sans-serif;color:#171717;line-height:1.6\">"
        + "<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" style=\"max-width:600px;margin:0 auto;background:#ffffff;border:1px solid #dce9e3;border-radius:12px;border-top:6px solid #73c9a8\"><tr><td style=\"padding:28px 32px 32px\">"
        + "<p style=\"margin:0 0 24px;text-align:center;font-family:Georgia,serif;font-size:27px;letter-spacing:3px;color:#173d30\">"
        + name.toUpperCase()
        + "</p><h1 style=\"margin:0 0 12px;font-size:24px;line-height:1.3;color:#171717\">Olá, "
        + escapeHtml(nome)
        + "!</h1><p style=\"margin:0 0 22px;font-size:15px\">A senha da sua conta no "
        + name
        + " foi alterada em "
        + quando
        + " (horário de Brasília).</p>"
        + "<p style=\"margin:0 0 22px;font-size:15px\">Se foi você, não precisa fazer nada. Se não foi, recupere o acesso agora:</p>"
        + "<p style=\"margin:0 0 24px\"><a href=\""
        + escapeHtml(recuperar)
        + "\" style=\"display:inline-block;padding:13px 24px;background:#73c9a8;color:#102d23;text-decoration:none;font-size:16px;font-weight:bold;border-radius:24px\">Recuperar o acesso</a></p>"
        + "<hr style=\"border:0;border-top:1px solid #dce9e3;margin:0 0 14px\"><p style=\"margin:0;font-family:Georgia,serif;font-size:15px;letter-spacing:1px;color:#315d4b\">"
        + name
        + "</p></td></tr></table></body></html>";
  }

  private String escapeHtml(String value) {
    return value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;");
  }
}
