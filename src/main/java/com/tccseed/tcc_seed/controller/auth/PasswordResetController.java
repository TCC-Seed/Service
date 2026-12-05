package com.tccseed.tcc_seed.controller.auth;

import com.tccseed.tcc_seed.controller.auth.dto.ForgotPasswordRequest;
import com.tccseed.tcc_seed.controller.auth.dto.MessageResponse;
import com.tccseed.tcc_seed.controller.auth.dto.ResetPasswordRequest;
import com.tccseed.tcc_seed.service.auth.PasswordResetService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "auth-controller")
@RequestMapping("/auth")
@RequiredArgsConstructor
public class PasswordResetController {

  private final PasswordResetService passwordResetService;

  @PostMapping("/forgot-password")
  public ResponseEntity<MessageResponse> forgotPassword(
      @Valid @RequestBody ForgotPasswordRequest request) {
    passwordResetService.requestPasswordReset(request.email());
    return ResponseEntity.ok(
        new MessageResponse(PasswordResetService.FORGOT_PASSWORD_MESSAGE));
  }

  @PostMapping("/reset-password")
  public ResponseEntity<MessageResponse> resetPassword(
      @Valid @RequestBody ResetPasswordRequest request) {
    passwordResetService.resetPassword(request.token(), request.newPassword());
    return ResponseEntity.ok(new MessageResponse(PasswordResetService.RESET_SUCCESS_MESSAGE));
  }
}
