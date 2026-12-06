package com.tccseed.tcc_seed.service.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tccseed.tcc_seed.config.PasswordResetProperties;
import com.tccseed.tcc_seed.domain.entity.Estudante;
import com.tccseed.tcc_seed.domain.entity.PasswordResetToken;
import com.tccseed.tcc_seed.exception.InvalidPasswordResetTokenException;
import com.tccseed.tcc_seed.repository.PasswordResetTokenRepository;
import com.tccseed.tcc_seed.repository.UsuarioRepository;
import com.tccseed.tcc_seed.service.auditoria.AuditoriaService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

  private static final Instant NOW = Instant.parse("2026-12-02T12:00:00Z");

  @Mock private UsuarioRepository usuarioRepository;
  @Mock private PasswordResetTokenRepository tokenRepository;
  @Mock private AuditoriaService auditoriaService;
  @Mock private ApplicationEventPublisher eventPublisher;
  @Mock private PasswordEncoder passwordEncoder;

  private PasswordResetService service;
  private PasswordResetProperties properties;

  @BeforeEach
  void setUp() {
    properties = new PasswordResetProperties();
    properties.getPasswordReset().setEmailEnabled(true);
    properties.setFrontendUrl("http://localhost:3000");
    properties.getPasswordReset().setTokenValidityMinutes(30);
    service =
        new PasswordResetService(
            usuarioRepository,
            tokenRepository,
            passwordEncoder,
            auditoriaService,
            properties,
            eventPublisher,
            Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void solicitaRecuperacaoParaEmailCadastradoComHashNoBanco() {
    Estudante usuario = usuario();
    when(usuarioRepository.findByEmailIgnoreCaseForUpdate("ana@example.com"))
        .thenReturn(Optional.of(usuario));

    service.requestPasswordReset("  ANA@EXAMPLE.COM ");

    ArgumentCaptor<PasswordResetToken> tokenCaptor =
        ArgumentCaptor.forClass(PasswordResetToken.class);
    verify(tokenRepository).save(tokenCaptor.capture());
    PasswordResetToken savedToken = tokenCaptor.getValue();
    assertEquals(64, savedToken.getTokenHash().length());
    assertEquals(NOW.plusSeconds(1800), savedToken.getExpiresAt());

    ArgumentCaptor<PasswordResetService.PasswordResetEmailRequested> eventCaptor =
        ArgumentCaptor.forClass(PasswordResetService.PasswordResetEmailRequested.class);
    verify(eventPublisher).publishEvent(eventCaptor.capture());
    String rawToken =
        eventCaptor
            .getValue()
            .link()
            .substring("http://localhost:3000/redefinir-senha?token=".length());
    assertEquals(hash(rawToken), savedToken.getTokenHash());
    verify(tokenRepository).invalidateActiveForUser(usuario, NOW);
    InOrder auditBeforeMutation = inOrder(auditoriaService, tokenRepository);
    auditBeforeMutation.verify(auditoriaService).identificarCadastroPublico();
    auditBeforeMutation.verify(tokenRepository).invalidateActiveForUser(usuario, NOW);
    auditBeforeMutation.verify(tokenRepository).save(any(PasswordResetToken.class));
  }

  @Test
  void limpezaAgendadaDefineContextoDeAuditoriaAntesDeExcluirTokens() {
    service.removeExpiredAndOldUsedTokens();

    InOrder auditBeforeMutation = inOrder(auditoriaService, tokenRepository);
    auditBeforeMutation.verify(auditoriaService).identificarCadastroPublico();
    auditBeforeMutation
        .verify(tokenRepository)
        .deleteExpiredOrOldUsed(NOW, NOW.minus(Duration.ofDays(7)));
  }

  @Test
  void emailInexistenteNaoCriaTokenNemPublicaEvento() {
    when(usuarioRepository.findByEmailIgnoreCaseForUpdate("desconhecido@example.com"))
        .thenReturn(Optional.empty());

    service.requestPasswordReset("desconhecido@example.com");

    verify(tokenRepository, never()).save(any());
    verify(eventPublisher, never()).publishEvent(any(Object.class));
  }

  @Test
  void redefineSenhaEInvalidaSessaoEOutrosTokens() {
    String rawToken = "token-valido";
    Estudante usuario = usuario();
    UUID oldJwtToken = UUID.randomUUID();
    usuario.setToken(oldJwtToken);
    PasswordResetToken resetToken = token(usuario, NOW.plusSeconds(10), null);
    resetToken.setTokenHash(hash(rawToken));
    when(usuarioRepository.findByIdForUpdate(usuario.getId())).thenReturn(Optional.of(usuario));
    when(tokenRepository.findByTokenHash(resetToken.getTokenHash()))
        .thenReturn(Optional.of(resetToken));
    when(tokenRepository.findByTokenHashForUpdate(resetToken.getTokenHash()))
        .thenReturn(Optional.of(resetToken));
    when(passwordEncoder.encode("nova-senha-123")).thenReturn("senha-criptografada");

    service.resetPassword(rawToken, "nova-senha-123");

    assertEquals("senha-criptografada", usuario.getSenha());
    assertNotEquals(oldJwtToken, usuario.getToken());
    assertEquals(NOW, resetToken.getUsedAt());
    verify(auditoriaService).identificarUsuario(usuario);
    verify(tokenRepository).invalidateActiveForUser(usuario, NOW);
  }

  @Test
  void rejeitaTokenExpiradoJaUsadoOuInexistente() {
    Estudante usuario = usuario();
    PasswordResetToken expired = token(usuario, NOW, null);
    expired.setTokenHash(hash("expirado"));
    PasswordResetToken used = token(usuario, NOW.plusSeconds(60), NOW.minusSeconds(1));
    used.setTokenHash(hash("usado"));
    when(tokenRepository.findByTokenHashForUpdate(hash("expirado")))
        .thenReturn(Optional.of(expired));
    when(tokenRepository.findByTokenHashForUpdate(hash("usado")))
        .thenReturn(Optional.of(used));
    when(tokenRepository.findByTokenHash(hash("expirado")))
        .thenReturn(Optional.of(expired));
    when(tokenRepository.findByTokenHash(hash("usado")))
        .thenReturn(Optional.of(used));
    when(tokenRepository.findByTokenHash(hash("ausente")))
        .thenReturn(Optional.empty());
    when(usuarioRepository.findByIdForUpdate(usuario.getId())).thenReturn(Optional.of(usuario));

    assertThrows(
        InvalidPasswordResetTokenException.class,
        () -> service.resetPassword("expirado", "senha1234"));
    assertThrows(
        InvalidPasswordResetTokenException.class,
        () -> service.resetPassword("usado", "senha1234"));
    assertThrows(
        InvalidPasswordResetTokenException.class,
        () -> service.resetPassword("ausente", "senha1234"));
    verify(passwordEncoder, never()).encode(any());
  }

  private PasswordResetToken token(Estudante usuario, Instant expiresAt, Instant usedAt) {
    PasswordResetToken token = new PasswordResetToken();
    token.setUsuario(usuario);
    token.setExpiresAt(expiresAt);
    token.setUsedAt(usedAt);
    return token;
  }

  private String hash(String token) {
    try {
      return HexFormat.of().formatHex(
          MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
    } catch (java.security.NoSuchAlgorithmException exception) {
      throw new IllegalStateException(exception);
    }
  }

  private Estudante usuario() {
    Estudante usuario = new Estudante();
    usuario.setId(12L);
    usuario.setEmail("ana@example.com");
    usuario.setUsername("ana");
    usuario.setSenha("senha-antiga");
    usuario.setToken(UUID.randomUUID());
    return usuario;
  }
}
