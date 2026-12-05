package com.tccseed.tcc_seed.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class PasswordResetProperties {

  private String name = "Seed";
  private String frontendUrl = "http://localhost:3000";
  private String mailFrom;
  private PasswordReset passwordReset = new PasswordReset();

  @Getter
  @Setter
  public static class PasswordReset {
    private boolean emailEnabled;
    private long tokenValidityMinutes = 30;
  }
}
