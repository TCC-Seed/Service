package com.tccseed.tcc_seed.controller.comunicacao;

import com.tccseed.tcc_seed.controller.comunicacao.dto.ComunicadoRequest;
import com.tccseed.tcc_seed.controller.comunicacao.dto.ComunicadoResultadoResponse;
import com.tccseed.tcc_seed.service.comunicacao.ComunicadoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "comunicacao-controller")
@RequestMapping("/comunicados")
@RequiredArgsConstructor
public class ComunicadoController {

  private final ComunicadoService comunicadoService;

  @PostMapping
  @Operation(
      summary = "Enviar comunicado aos estudantes da IES do funcionário",
      description =
          "Exclusivo para funcionários. Envia e-mails individuais e retorna os totais de sucesso e falha.")
  public ResponseEntity<ComunicadoResultadoResponse> enviar(
      @Valid @RequestBody ComunicadoRequest request, Authentication authentication) {
    String role =
        authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .filter(authority -> authority.startsWith("ROLE_"))
            .findFirst()
            .orElse("");
    return ResponseEntity.ok(
        comunicadoService.enviar(request, UUID.fromString(authentication.getName()), role));
  }
}
