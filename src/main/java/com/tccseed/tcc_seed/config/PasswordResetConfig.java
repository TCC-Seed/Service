package com.tccseed.tcc_seed.config;

import jakarta.annotation.PostConstruct;
import java.net.URI;
import java.util.concurrent.Executor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableAsync
@EnableScheduling
@EnableConfigurationProperties(PasswordResetProperties.class)
public class PasswordResetConfig {

  private final PasswordResetProperties appProperties;
  private final Environment environment;

  public PasswordResetConfig(PasswordResetProperties appProperties, Environment environment) {
    this.appProperties = appProperties;
    this.environment = environment;
  }

  @PostConstruct
  void validateMailConfigurationWhenEnabled() {
    if (!appProperties.getPasswordReset().isEmailEnabled()) {
      return;
    }
    require("spring.mail.host");
    require("spring.mail.username");
    require("spring.mail.password");
    require("app.mail-from");
    require("app.frontend-url");
    URI frontend = URI.create(appProperties.getFrontendUrl());
    if (frontend.getScheme() == null || frontend.getHost() == null) {
      throw new IllegalStateException("FRONTEND_URL deve ser uma URL absoluta.");
    }
    if (appProperties.getPasswordReset().getTokenValidityMinutes() < 1) {
      throw new IllegalStateException("A validade do token precisa ser maior que zero.");
    }
  }

  @Bean(name = "passwordResetExecutor")
  public Executor passwordResetExecutor() {
    ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
    executor.setCorePoolSize(1);
    executor.setMaxPoolSize(2);
    executor.setQueueCapacity(100);
    executor.setThreadNamePrefix("password-reset-mail-");
    executor.initialize();
    return executor;
  }

  @Bean
  public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration cors = new CorsConfiguration();
    URI frontend = URI.create(appProperties.getFrontendUrl());
    cors.setAllowedOrigins(
        java.util.List.of(frontend.getScheme() + "://" + frontend.getRawAuthority()));
    cors.setAllowedMethods(java.util.List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    cors.setAllowedHeaders(java.util.List.of("Authorization", "Content-Type", "X-XSRF-TOKEN"));
    cors.setAllowCredentials(true);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", cors);
    return source;
  }

  private void require(String property) {
    if (environment.getProperty(property) == null || environment.getProperty(property).isBlank()) {
      throw new IllegalStateException(
          "A configuração " + property + " é obrigatória quando PASSWORD_RESET_EMAIL_ENABLED=true.");
    }
  }

}
