package com.tccseed.tcc_seed.service.estudante;

import com.tccseed.tcc_seed.controller.estudante.dto.ContaExclusaoRequest;
import com.tccseed.tcc_seed.controller.estudante.dto.EstudanteAtualizacaoRequest;
import com.tccseed.tcc_seed.controller.estudante.dto.EstudanteResponse;
import com.tccseed.tcc_seed.controller.estudante.dto.SenhaAtualizacaoRequest;
import com.tccseed.tcc_seed.domain.entity.Estudante;
import com.tccseed.tcc_seed.domain.entity.Usuario;
import com.tccseed.tcc_seed.domain.enums.TipoUsuario;
import com.tccseed.tcc_seed.exception.CampoInvalidoException;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.UsuarioRepository;
import com.tccseed.tcc_seed.service.auditoria.AuditoriaService;
import com.tccseed.tcc_seed.service.auth.SenhaAlterada;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
@RequiredArgsConstructor
public class EstudanteService {
  private final UsuarioRepository usuarios;
  private final EstudanteRepository estudantes;
  private final AuditoriaService auditoria;
  private final PasswordEncoder passwordEncoder;
  private final ApplicationEventPublisher eventos;
  private final Clock clock;

  @Transactional(readOnly = true)
  public EstudanteResponse consultar(String principal) {
    return resposta(titular(principal, false));
  }

  public EstudanteResponse atualizar(String principal, EstudanteAtualizacaoRequest request) {
    Estudante estudante = titular(principal, true);
    auditoria.identificarUsuario(estudante);
    String email = request.email() == null ? null : request.email().trim().toLowerCase(Locale.ROOT);
    String username = request.username() == null ? null : request.username().trim();
    String matricula = request.matricula() == null ? null : request.matricula().trim();
    conferirDisponibilidade(estudante.getId(), email, username, matricula);
    if (email != null) {
      estudante.setEmail(email);
    }
    if (username != null) {
      estudante.setUsername(username);
    }
    if (request.nome() != null) {
      estudante.setNome(request.nome().trim());
    }
    if (matricula != null) {
      estudante.setMatricula(matricula);
    }
    if (request.nascimento() != null) {
      estudante.setNascimento(request.nascimento());
    }
    if (request.genero() != null) {
      estudante.setGenero(request.genero());
    }
    if (request.paisOrigem() != null) {
      estudante.setPaisOrigem(request.paisOrigem().trim());
    }
    if (request.lembreteDiario() != null) {
      estudante.setLembreteDiario(request.lembreteDiario());
    }
    try {
      estudantes.flush();
    } catch (DataIntegrityViolationException exception) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "E-mail, username ou matrícula já cadastrados ou dados incompatíveis com o cadastro.",
          exception);
    }
    return resposta(estudante);
  }

  public void alterarSenha(String principal, SenhaAtualizacaoRequest request) {
    Estudante estudante = titular(principal, true);
    conferirSenha(estudante, request.senhaAtual());
    auditoria.identificarUsuario(estudante);
    estudante.setSenha(passwordEncoder.encode(request.novaSenha()));
    // Todos os JWTs anteriores referenciam o UUID antigo e deixam de autenticar.
    estudante.setToken(UUID.randomUUID());
    estudantes.flush();
    eventos.publishEvent(
        new SenhaAlterada(estudante.getEmail(), estudante.getNome(), LocalDateTime.now(clock)));
  }

  public void excluir(String principal, ContaExclusaoRequest request) {
    Estudante estudante = titular(principal, true);
    conferirSenha(estudante, request.senhaAtual());
    auditoria.identificarUsuario(estudante);
    try {
      // A herança JOINED remove tanto estudante quanto usuario, sem remover a IES.
      estudantes.delete(estudante);
      estudantes.flush();
    } catch (DataIntegrityViolationException exception) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "A conta possui dados dependentes e não pode ser excluída.",
          exception);
    }
  }

  private void conferirDisponibilidade(Long id, String email, String username, String matricula) {
    if (email != null && usuarios.existsByEmailIgnoreCaseAndIdNot(email, id)) {
      throw new CampoInvalidoException(
          HttpStatus.CONFLICT, "email", "Este e-mail já está cadastrado.");
    }
    if (username != null && usuarios.existsByUsernameAndIdNot(username, id)) {
      throw new CampoInvalidoException(
          HttpStatus.CONFLICT, "username", "Este usuário já está em uso.");
    }
    if (matricula != null && estudantes.existsByMatriculaAndIdNot(matricula, id)) {
      throw new CampoInvalidoException(
          HttpStatus.CONFLICT, "matricula", "Esta matrícula já está cadastrada.");
    }
  }

  private Estudante titular(String principal, boolean bloquear) {
    if (principal == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    UUID token;
    try {
      token = UUID.fromString(principal);
    } catch (IllegalArgumentException exception) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, null, exception);
    }
    if (bloquear) {
      var estudante = estudantes.findByTokenForUpdate(token);
      if (estudante.isPresent()) {
        return exigirEstudante(estudante.get());
      }
    }
    var usuario =
        usuarios
            .findByToken(token)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    Estudante estudante = exigirEstudante(usuario);
    if (bloquear) {
      // Uma credencial rotacionada enquanto aguardávamos o bloqueio não pode ser reutilizada.
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    return estudante;
  }

  private Estudante exigirEstudante(Usuario usuario) {
    if (!(usuario instanceof Estudante estudante) || usuario.getTipo() != TipoUsuario.ESTUDANTE) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Operação exclusiva de estudante.");
    }
    return estudante;
  }

  private void conferirSenha(Estudante estudante, String senha) {
    if (senha == null || !passwordEncoder.matches(senha, estudante.getSenha())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Senha atual incorreta.");
    }
  }

  private EstudanteResponse resposta(Estudante estudante) {
    return new EstudanteResponse(
        estudante.getId(),
        estudante.getEmail(),
        estudante.getUsername(),
        estudante.getNome(),
        estudante.getMatricula(),
        estudante.getNascimento(),
        estudante.getGenero(),
        estudante.getPaisOrigem(),
        estudante.getIes().getId(),
        estudante.isLembreteDiario());
  }
}
