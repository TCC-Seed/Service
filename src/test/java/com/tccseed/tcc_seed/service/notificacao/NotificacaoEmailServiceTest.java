package com.tccseed.tcc_seed.service.notificacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tccseed.tcc_seed.config.PasswordResetProperties;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;

@ExtendWith(MockitoExtension.class)
class NotificacaoEmailServiceTest {
  @Mock JavaMailSender mailSender;

  private NotificacaoEmailService service;

  @BeforeEach
  void setUp() {
    PasswordResetProperties properties = new PasswordResetProperties();
    properties.setName("Seed");
    properties.setMailFrom("no-reply@example.test");
    properties.setFrontendUrl("https://app.example.test//");
    service = new NotificacaoEmailService(mailSender, properties);
  }

  @Test
  void enviaComAssuntoDoModeloENomeDoApp() throws Exception {
    MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
    when(mailSender.createMimeMessage()).thenReturn(message);

    assertTrue(service.enviar("ana@example.test", modelo()));

    verify(mailSender).send(message);
    assertEquals("Como você está hoje? - Seed", message.getSubject());
    assertEquals("ana@example.test", message.getAllRecipients()[0].toString());
  }

  @Test
  void falhaDeEnvioNaoInterrompeEDevolveFalso() {
    when(mailSender.createMimeMessage()).thenThrow(new IllegalStateException("SMTP fora"));

    assertFalse(service.enviar("ana@example.test", modelo()));

    verify(mailSender, never()).send(any(MimeMessage.class));
  }

  @Test
  void enderecoDoAppNaoDuplicaABarra() {
    assertEquals(
        "https://app.example.test/app/estudante/registro",
        service.enderecoDoApp("/app/estudante/registro"));
  }

  private ModeloDeEmail modelo() {
    return new ModeloDeEmail(
        "Como você está hoje?", null, "Olá!", List.of("P"), "Ir", "https://x", "R");
  }
}
