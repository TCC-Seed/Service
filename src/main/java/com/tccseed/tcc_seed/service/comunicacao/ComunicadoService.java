package com.tccseed.tcc_seed.service.comunicacao;

import com.tccseed.tcc_seed.config.PasswordResetProperties;
import com.tccseed.tcc_seed.controller.comunicacao.dto.ComunicadoRequest;
import com.tccseed.tcc_seed.controller.comunicacao.dto.ComunicadoResultadoResponse;
import com.tccseed.tcc_seed.domain.entity.Funcionario;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.FuncionarioRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ComunicadoService {

  private static final int TAMANHO_LOTE = 50;

  private final FuncionarioRepository funcionarioRepository;
  private final EstudanteRepository estudanteRepository;
  private final ObjectProvider<ComunicadoEmailService> emailServiceProvider;
  private final PasswordResetProperties properties;

  public ComunicadoResultadoResponse enviar(ComunicadoRequest request, UUID token, String role) {
    if (!"ROLE_FUNCIONARIO".equals(role)) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN, "O envio de comunicados exige a role ROLE_FUNCIONARIO.");
    }
    if (!properties.getPasswordReset().isEmailEnabled()) {
      throw new ResponseStatusException(
          HttpStatus.SERVICE_UNAVAILABLE, "O envio de e-mails não está habilitado.");
    }
    ComunicadoEmailService emailService = emailServiceProvider.getIfAvailable();
    if (emailService == null) {
      throw new ResponseStatusException(
          HttpStatus.SERVICE_UNAVAILABLE, "O serviço de e-mail não está disponível.");
    }

    Funcionario funcionario =
        funcionarioRepository
            .findComIesByToken(token)
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "A operação exige um funcionário autenticado."));
    Long iesId = funcionario.getIes().getId();
    String nomeIes = funcionario.getIes().getNome();
    int destinatarios = 0;
    int enviados = 0;
    int falhas = 0;

    for (int pagina = 0; ; pagina++) {
      Page<String> emails =
          estudanteRepository.findEmailsByIesId(iesId, PageRequest.of(pagina, TAMANHO_LOTE));
      for (String email : emails.getContent()) {
        destinatarios++;
        try {
          emailService.enviar(email, request.assunto(), request.corpo(), nomeIes);
          enviados++;
        } catch (Exception exception) {
          falhas++;
        }
      }
      if (!emails.hasNext()) {
        break;
      }
    }

    return new ComunicadoResultadoResponse(destinatarios, enviados, falhas);
  }
}
