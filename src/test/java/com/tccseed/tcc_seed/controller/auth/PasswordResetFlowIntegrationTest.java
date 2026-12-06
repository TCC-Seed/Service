package com.tccseed.tcc_seed.controller.auth;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tccseed.tcc_seed.domain.entity.Estudante;
import com.tccseed.tcc_seed.domain.entity.PasswordResetToken;
import com.tccseed.tcc_seed.repository.PasswordResetTokenRepository;
import com.tccseed.tcc_seed.repository.UsuarioRepository;
import com.tccseed.tcc_seed.service.auditoria.AuditoriaService;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Properties;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import jakarta.servlet.http.Cookie;
import org.springframework.mail.javamail.JavaMailSender;

@SpringBootTest(
    properties = {
      "JWT_SECRET=local-test-secret-that-is-at-least-32-bytes-long",
      "spring.datasource.url=jdbc:h2:mem:password-reset;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.datasource.driver-class-name=org.h2.Driver",
      "spring.jpa.hibernate.ddl-auto=none",
      "PASSWORD_RESET_EMAIL_ENABLED=true",
      "SMTP_HOST=localhost",
      "SMTP_PORT=587",
      "SMTP_USER=test@example.com",
      "SMTP_PASS=test-password",
      "MAIL_FROM=test@example.com",
      "FRONTEND_URL=http://localhost:3000"
    })
@AutoConfigureMockMvc
class PasswordResetFlowIntegrationTest {

  @Autowired private MockMvc mockMvc;

  @MockitoBean private UsuarioRepository usuarioRepository;
  @MockitoBean private PasswordResetTokenRepository tokenRepository;
  @MockitoBean private JavaMailSender mailSender;
  @MockitoBean private AuditoriaService auditoriaService;

  private final AtomicReference<PasswordResetToken> savedToken = new AtomicReference<>();
  private final AtomicReference<String> resetLink = new AtomicReference<>();
  private CountDownLatch emailSent;
  private Estudante usuario;

  @BeforeEach
  void setUp() {
    emailSent = new CountDownLatch(1);
    savedToken.set(null);
    resetLink.set(null);
    usuario = new Estudante();
    usuario.setId(42L);
    usuario.setEmail("ana@example.com");
    usuario.setUsername("ana");
    usuario.setSenha("senha-antiga");
    usuario.setToken(UUID.randomUUID());

    when(usuarioRepository.findByEmailIgnoreCaseForUpdate("ana@example.com"))
        .thenReturn(java.util.Optional.of(usuario));
    when(usuarioRepository.findByIdForUpdate(42L)).thenReturn(java.util.Optional.of(usuario));
    when(tokenRepository.save(any(PasswordResetToken.class)))
        .thenAnswer(
            invocation -> {
              PasswordResetToken token = invocation.getArgument(0);
              savedToken.set(token);
              return token;
            });
    when(mailSender.createMimeMessage())
        .thenAnswer(invocation -> new MimeMessage(Session.getInstance(new Properties())));
    doAnswer(
            invocation -> {
              MimeMessage message = invocation.getArgument(0);
              resetLink.set(findResetLink(message.getContent()));
              emailSent.countDown();
              return null;
            })
        .when(mailSender)
        .send(any(MimeMessage.class));
    when(tokenRepository.findByTokenHash(anyString()))
        .thenAnswer(invocation -> java.util.Optional.ofNullable(savedToken.get()));
    when(tokenRepository.findByTokenHashForUpdate(anyString()))
        .thenAnswer(invocation -> java.util.Optional.ofNullable(savedToken.get()));
  }

  @Test
  void solicitaRedefineERejeitaReutilizacaoDoMesmoToken() throws Exception {
    Cookie csrfCookie =
        mockMvc
            .perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getCookie("XSRF-TOKEN");
    assertNotNull(csrfCookie);
    String csrfToken = csrfCookie.getValue();

    mockMvc
        .perform(
            post("/auth/forgot-password")
                .cookie(csrfCookie)
                .header("X-XSRF-TOKEN", csrfToken)
                .contentType("application/json")
                .content("{\"email\":\" ANA@example.com \"}"))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.message")
                .value("Se este email estiver cadastrado, enviaremos um link de recuperação."));

    assertNotNull(savedToken.get());
    assertTrue(emailSent.await(5, TimeUnit.SECONDS));
    String link = resetLink.get();
    assertNotNull(link);
    String rawToken = link.substring(link.indexOf("?token=") + "?token=".length());
    assertNotEquals(rawToken, savedToken.get().getTokenHash());
    when(tokenRepository.findByTokenHashForUpdate(hash(rawToken)))
        .thenReturn(java.util.Optional.of(savedToken.get()));

    mockMvc
        .perform(
            post("/auth/reset-password")
                .cookie(csrfCookie)
                .header("X-XSRF-TOKEN", csrfToken)
                .contentType("application/json")
                .content("{\"token\":\"" + rawToken + "\",\"newPassword\":\"nova-senha-123\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("Senha redefinida com sucesso."));

    mockMvc
        .perform(
            post("/auth/reset-password")
                .cookie(csrfCookie)
                .header("X-XSRF-TOKEN", csrfToken)
                .contentType("application/json")
                .content("{\"token\":\"" + rawToken + "\",\"newPassword\":\"outra-senha-123\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Link inválido ou expirado."));
  }

  private String hash(String token) throws Exception {
    return HexFormat.of().formatHex(
        MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
  }

  private String findResetLink(Object content) throws Exception {
    if (content instanceof String text) {
      Matcher matcher =
          Pattern.compile("http://localhost:3000/redefinir-senha\\?token=[A-Za-z0-9_-]+")
              .matcher(text);
      if (matcher.find()) {
        return matcher.group();
      }
    } else if (content instanceof Multipart multipart) {
      for (int index = 0; index < multipart.getCount(); index++) {
        String link = findResetLink(multipart.getBodyPart(index).getContent());
        if (link != null) {
          return link;
        }
      }
    }
    return null;
  }
}
