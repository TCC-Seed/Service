package com.tccseed.tcc_seed.service.auth;

import com.tccseed.tcc_seed.config.PasswordResetProperties;
import com.tccseed.tcc_seed.domain.entity.PasswordResetToken;
import com.tccseed.tcc_seed.domain.entity.Usuario;
import com.tccseed.tcc_seed.exception.InvalidPasswordResetTokenException;
import com.tccseed.tcc_seed.exception.PasswordResetUnavailableException;
import com.tccseed.tcc_seed.repository.PasswordResetTokenRepository;
import com.tccseed.tcc_seed.repository.UsuarioRepository;
import com.tccseed.tcc_seed.service.auditoria.AuditoriaService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PasswordResetService {

  private static final Duration USED_TOKEN_RETENTION = Duration.ofDays(7);
  private static final SecureRandom SECURE_RANDOM = new SecureRandom();

  public static final String RECOVERY_REQUEST_MESSAGE =
      "Se este email estiver cadastrado, enviaremos um link de recuperação.";
  public static final String RESET_SUCCESS_MESSAGE = "Senha redefinida com sucesso.";

  private final UsuarioRepository usuarioRepository;
  private final PasswordResetTokenRepository tokenRepository;
  private final PasswordEncoder passwordEncoder;
  private final AuditoriaService auditoriaService;
  private final PasswordResetProperties appProperties;
  private final ApplicationEventPublisher eventPublisher;
  private final Clock clock;

  @Transactional
  public void requestPasswordReset(String emailRecebido) {
    garantirEmailHabilitado();
    String email = emailRecebido.trim().toLowerCase(Locale.ROOT);
    usuarioRepository
        .findByEmailIgnoreCaseForUpdate(email)
        .ifPresent(this::criarTokenEPublicarEmail);
  }

  @Transactional
  public void resetPassword(String rawToken, String newPassword) {
    garantirEmailHabilitado();
    Instant now = clock.instant();
    String tokenHash = hashToken(rawToken);
    PasswordResetToken resetToken =
        tokenRepository
            .findByTokenHash(tokenHash)
            .orElseThrow(InvalidPasswordResetTokenException::new);
    Usuario usuario =
        usuarioRepository
            .findByIdForUpdate(resetToken.getUsuario().getId())
            .orElseThrow(InvalidPasswordResetTokenException::new);
    resetToken =
        tokenRepository
            .findByTokenHashForUpdate(tokenHash)
            .orElseThrow(InvalidPasswordResetTokenException::new);

    if (resetToken.getUsedAt() != null || !resetToken.getExpiresAt().isAfter(now)) {
      throw new InvalidPasswordResetTokenException();
    }

    auditoriaService.identificarUsuario(usuario);
    usuario.setSenha(passwordEncoder.encode(newPassword));
    usuario.setToken(UUID.randomUUID());
    resetToken.setUsedAt(now);
    tokenRepository.invalidateActiveForUser(usuario, now);
  }

  private void criarTokenEPublicarEmail(Usuario usuario) {
    // Solicitação de recuperação é pública e não comprova que o solicitante controla a conta.
    // O contexto precisa ser definido antes da invalidação e da criação dos tokens auditados.
    auditoriaService.identificarCadastroPublico();
    Instant now = clock.instant();
    tokenRepository.invalidateActiveForUser(usuario, now);

    String rawToken = generateToken();
    long validityMinutes = appProperties.getPasswordReset().getTokenValidityMinutes();
    PasswordResetToken resetToken = new PasswordResetToken();
    resetToken.setUsuario(usuario);
    resetToken.setTokenHash(hashToken(rawToken));
    resetToken.setCreatedAt(now);
    resetToken.setExpiresAt(now.plusSeconds(validityMinutes * 60));
    tokenRepository.save(resetToken);

    String base = semBarrasFinais(appProperties.getFrontendUrl());
    String link = base + "/redefinir-senha?token=" + rawToken;
    eventPublisher.publishEvent(
        new PasswordResetEmailRequested(usuario.getEmail(), link, validityMinutes));
  }

  @Scheduled(cron = "0 0 3 * * *")
  @Transactional
  public void removeExpiredAndOldUsedTokens() {
    // A limpeza agendada é uma mutação iniciada pelo sistema, sem usuário autenticado.
    auditoriaService.identificarCadastroPublico();
    Instant now = clock.instant();
    tokenRepository.deleteExpiredOrOldUsed(now, now.minus(USED_TOKEN_RETENTION));
  }

  private String generateToken() {
    byte[] bytes = new byte[32];
    SECURE_RANDOM.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  private String semBarrasFinais(String url) {
    int fim = url.length();
    while (fim > 0 && url.charAt(fim - 1) == '/') {
      fim--;
    }
    return url.substring(0, fim);
  }

  private String hashToken(String token) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 não está disponível.", exception);
    }
  }

  public record PasswordResetEmailRequested(String to, String link, long validityMinutes) {}

  private void garantirEmailHabilitado() {
    if (!appProperties.getPasswordReset().isEmailEnabled()) {
      throw new PasswordResetUnavailableException();
    }
  }
}
