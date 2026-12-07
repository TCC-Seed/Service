package com.tccseed.tcc_seed.controller.funcionario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tccseed.tcc_seed.service.funcionario.ExportacaoFuncionarioService;
import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

class ExportacaoFuncionarioControllerTest {
  private ExportacaoFuncionarioService service;
  private ExportacaoFuncionarioController controller;

  @BeforeEach
  void preparar() {
    service = mock(ExportacaoFuncionarioService.class);
    controller =
        new ExportacaoFuncionarioController(
            service,
            Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneId.of("America/Sao_Paulo")));
  }

  @Test
  void retornaZipComNomeInstituicaoDataLocalETransmiteAResposta() throws Exception {
    Authentication authentication = mock(Authentication.class);
    when(authentication.getName()).thenReturn("token-funcionario");
    doReturn(List.of(new SimpleGrantedAuthority("ROLE_FUNCIONARIO")))
        .when(authentication)
        .getAuthorities();
    when(service.obterIesId("token-funcionario")).thenReturn(23L);

    var response = controller.exportarCsv(authentication);
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    response.getBody().writeTo(output);

    assertEquals("application/zip", response.getHeaders().getContentType().toString());
    assertTrue(
        response
            .getHeaders()
            .getFirst("Content-Disposition")
            .contains("exportacao-ies-23-2026-12-06.zip"));
    verify(service).escreverZip("token-funcionario", output);
  }

  @Test
  void negaAcessoAEstudanteEUsuarioSemPerfilDeFuncionario() {
    Authentication estudante = mock(Authentication.class);
    doReturn(List.of(new SimpleGrantedAuthority("ROLE_ESTUDANTE")))
        .when(estudante)
        .getAuthorities();

    ResponseStatusException denied =
        assertThrows(ResponseStatusException.class, () -> controller.exportarCsv(estudante));
    assertEquals(HttpStatus.FORBIDDEN, denied.getStatusCode());
    assertThrows(ResponseStatusException.class, () -> controller.exportarCsv(null));
    verify(service, never()).obterIesId("token-funcionario");
  }
}
