package com.tccseed.tcc_seed.controller.funcionario;

import com.tccseed.tcc_seed.service.funcionario.ExportacaoFuncionarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
@RequestMapping("/funcionario/exportacao")
@RequiredArgsConstructor
public class ExportacaoFuncionarioController {
  private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

  private final ExportacaoFuncionarioService service;
  private final Clock clock;

  @GetMapping(value = "/csv", produces = "application/zip")
  @Operation(
      summary = "Exportar dados da IES em CSV",
      description =
          "Gera um ZIP com CSVs de estudantes, funcionários, respostas do formulário base e formulários personalizados da IES do funcionário autenticado. A geração é limitada à IES da sessão. O formato dos arquivos está descrito em docs/exportacao-ies-csv.md.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Arquivo ZIP transmitido em streaming"),
    @ApiResponse(responseCode = "401", description = "Autenticação ausente ou inválida"),
    @ApiResponse(responseCode = "403", description = "Acesso exclusivo para funcionários")
  })
  public ResponseEntity<StreamingResponseBody> exportarCsv(Authentication authentication) {
    if (authentication == null
        || !authentication
            .getAuthorities()
            .contains(new SimpleGrantedAuthority("ROLE_FUNCIONARIO"))) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN, "Acesso exclusivo para funcionários.");
    }
    Long iesId = service.obterIesId(authentication.getName());
    String nomeArquivo =
        "exportacao-ies-" + iesId + "-" + LocalDate.now(clock).format(DATE_FORMAT) + ".zip";
    StreamingResponseBody stream = output -> service.escreverZip(authentication.getName(), output);
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType("application/zip"))
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            ContentDisposition.attachment().filename(nomeArquivo).build().toString())
        .cacheControl(CacheControl.noStore())
        .body(stream);
  }
}
