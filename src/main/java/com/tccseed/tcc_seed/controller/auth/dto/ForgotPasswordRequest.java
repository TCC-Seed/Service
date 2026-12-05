package com.tccseed.tcc_seed.controller.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ForgotPasswordRequest(@NotBlank @Email @Size(max = 254) String email) {
  public ForgotPasswordRequest {
    if (email != null) {
      email = email.trim();
    }
  }
}
