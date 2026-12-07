package com.tccseed.tcc_seed.service.comunicacao;

import com.tccseed.tcc_seed.config.PasswordResetProperties;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "app.password-reset", name = "email-enabled", havingValue = "true")
public class ComunicadoEmailService {

  private final JavaMailSender mailSender;
  private final String mailFrom;
  private final String applicationName;

  public ComunicadoEmailService(JavaMailSender mailSender, PasswordResetProperties properties) {
    this.mailSender = mailSender;
    this.mailFrom = properties.getMailFrom();
    this.applicationName = properties.getName();
  }

  public void enviar(String destinatario, String assunto, String corpo, String nomeIes)
      throws MessagingException, UnsupportedEncodingException {
    MimeMessage message = mailSender.createMimeMessage();
    MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
    helper.setFrom(mailFrom, applicationName);
    helper.setTo(destinatario);
    helper.setSubject(assunto);
    helper.setText(textoSimples(assunto, corpo, nomeIes), textoHtml(assunto, corpo, nomeIes));
    mailSender.send(message);
  }

  private String textoSimples(String assunto, String corpo, String nomeIes) {
    return "Comunicado da "
        + nomeIes
        + "\n\n"
        + assunto
        + "\n\n"
        + corpo
        + "\n\nEsta mensagem foi enviada pelo "
        + applicationName
        + ". Por favor, não responda a este e-mail.";
  }

  private String textoHtml(String assunto, String corpo, String nomeIes) {
    String nomeAplicacao = escapeHtml(applicationName);
    String assuntoSeguro = escapeHtml(assunto);
    String corpoSeguro =
        escapeHtml(corpo).replace("\r\n", "\n").replace("\r", "\n").replace("\n", "<br>");
    String nomeIesSeguro = escapeHtml(nomeIes);
    return "<html><body style=\"margin:0;padding:32px 16px;background-color:#f6fbf9;font-family:Arial,sans-serif;color:#171717;line-height:1.6\">"
        + "<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" style=\"max-width:600px;margin:0 auto;background:#ffffff;border:1px solid #dce9e3;border-radius:12px;border-top:6px solid #73c9a8\"><tr><td style=\"padding:28px 32px 32px\">"
        + "<p style=\"margin:0 0 24px;text-align:center;font-family:Georgia,serif;font-size:27px;letter-spacing:3px;color:#173d30\">"
        + nomeAplicacao.toUpperCase()
        + "</p><p style=\"margin:0 0 12px;font-size:14px;color:#315d4b\">Comunicado da "
        + nomeIesSeguro
        + "</p><h1 style=\"margin:0 0 18px;font-size:24px;line-height:1.3;color:#171717\">"
        + assuntoSeguro
        + "</h1><p style=\"margin:0 0 24px;font-size:15px\">"
        + corpoSeguro
        + "</p><hr style=\"border:0;border-top:1px solid #dce9e3;margin:0 0 14px\"><p style=\"margin:0;font-size:14px;color:#555\">Esta mensagem foi enviada pelo "
        + nomeAplicacao
        + ". Por favor, não responda a este e-mail.</p><p style=\"margin:12px 0 0;font-family:Georgia,serif;font-size:15px;letter-spacing:1px;color:#315d4b\">"
        + nomeAplicacao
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
