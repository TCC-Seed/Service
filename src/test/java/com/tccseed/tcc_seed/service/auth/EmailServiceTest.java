package com.tccseed.tcc_seed.service.auth;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tccseed.tcc_seed.config.PasswordResetProperties;
import jakarta.mail.Session;
import jakarta.mail.Multipart;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {
  @Mock JavaMailSender mailSender;

  private PasswordResetProperties properties;
  private EmailService service;

  @BeforeEach
  void setUp() {
    properties = new PasswordResetProperties();
    properties.setName("Seed & <Saúde>");
    properties.setMailFrom("no-reply@example.test");
    service = new EmailService(mailSender, properties);
  }

  @Test
  void enviaEmailEmTextoEHtmlComEscapeDeConteudo() throws Exception {
    MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
    when(mailSender.createMimeMessage()).thenReturn(message);

    service.sendPasswordResetEmail("user@example.test", "https://example.test/reset?a=1&b=2", 30);

    verify(mailSender).send(message);
    String content = texto(message.getContent());
    assertTrue(content.contains("Seed &amp; &lt;Saúde&gt;"));
    assertTrue(content.contains("https://example.test/reset?a=1&amp;b=2"));
    assertTrue(content.contains("30 minutos"));
  }

  @Test
  void falhaDeEnvioEAbsorvida() {
    when(mailSender.createMimeMessage()).thenThrow(new IllegalStateException("SMTP indisponível"));

    assertDoesNotThrow(() -> service.sendPasswordResetEmail("user@example.test", "link", 30));

    verify(mailSender, never()).send(any(MimeMessage.class));
  }

  @Test
  void eventoDeResetDisparaEnvio() {
    MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
    when(mailSender.createMimeMessage()).thenReturn(message);

    service.sendAfterCommit(
        new PasswordResetService.PasswordResetEmailRequested("user@example.test", "https://example.test", 15));

    verify(mailSender).send(message);
  }

  private String texto(Object content) throws Exception {
    if (content instanceof Multipart multipart) {
      StringBuilder result = new StringBuilder();
      for (int index = 0; index < multipart.getCount(); index++) {
        result.append(texto(multipart.getBodyPart(index).getContent()));
      }
      return result.toString();
    }
    return content.toString();
  }
}
