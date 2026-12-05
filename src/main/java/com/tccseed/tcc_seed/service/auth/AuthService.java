package com.tccseed.tcc_seed.service.auth;

import com.tccseed.tcc_seed.controller.auth.dto.EstudanteCadastroRequest;
import com.tccseed.tcc_seed.controller.auth.dto.FuncionarioCadastroRequest;
import com.tccseed.tcc_seed.controller.auth.dto.FuncionarioCadastroResponse;
import com.tccseed.tcc_seed.controller.auth.dto.LoginRequest;
import com.tccseed.tcc_seed.controller.auth.dto.UsuarioResponse;
import com.tccseed.tcc_seed.domain.entity.Estudante;
import com.tccseed.tcc_seed.domain.entity.Funcionario;
import com.tccseed.tcc_seed.domain.entity.Ies;
import com.tccseed.tcc_seed.domain.entity.Usuario;
import com.tccseed.tcc_seed.domain.enums.TipoUsuario;
import com.tccseed.tcc_seed.exception.CampoInvalidoException;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.FuncionarioRepository;
import com.tccseed.tcc_seed.repository.UsuarioRepository;
import com.tccseed.tcc_seed.security.JwtService;
import com.tccseed.tcc_seed.service.auditoria.AuditoriaService;
import com.tccseed.tcc_seed.service.ies.IesService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuthService {

  private static final int IDADE_MINIMA_DO_ESTUDANTE = 18;

  private final UsuarioRepository usuarioRepository;
  private final EstudanteRepository estudanteRepository;
  private final FuncionarioRepository funcionarioRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final IesService iesService;
  private final AuditoriaService auditoriaService;
  private final Clock clock;

  @Transactional
  public UsuarioResponse cadastrarEstudante(EstudanteCadastroRequest request) {
    auditoriaService.identificarCadastroPublico();
    validarIdadeMinima(request.nascimento());
    validarEmailDisponivel(request.email());
    validarUsernameDisponivel(request.username());
    if (estudanteRepository.existsByMatricula(request.matricula().trim())) {
      throw new CampoInvalidoException(
          HttpStatus.CONFLICT, "matricula", "Esta matrícula já está cadastrada.");
    }

    Estudante estudante = new Estudante();
    preencherCamposComuns(
        estudante, request.email(), request.username(), request.senha(), TipoUsuario.ESTUDANTE);
    registrarAceiteDoAviso(estudante, request.versaoAvisoPrivacidade());
    estudante.setNome(request.nome().trim());
    estudante.setMatricula(request.matricula().trim());
    estudante.setNascimento(request.nascimento());
    estudante.setPaisOrigem(request.paisOrigem().trim());
    estudante.setIes(iesService.obterParaCadastroEstudante(request.iesId()));
    return salvar(estudante);
  }

  @Transactional
  public FuncionarioCadastroResponse cadastrarFuncionario(FuncionarioCadastroRequest request) {
    auditoriaService.identificarCadastroPublico();
    if (!request.isVinculoValido()) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Informe iesId e chaveIes, ou apenas novaIes.");
    }
    validarEmailDisponivel(request.email());
    validarUsernameDisponivel(request.username());

    Funcionario funcionario = new Funcionario();
    preencherCamposComuns(
        funcionario, request.email(), request.username(), request.senha(), TipoUsuario.FUNCIONARIO);
    registrarAceiteDoAviso(funcionario, request.versaoAvisoPrivacidade());
    funcionario.setNome(request.nome().trim());
    funcionario.setFormacao(request.formacao().trim());
    boolean criouIes = request.novaIes() != null;
    Ies ies =
        criouIes
            ? iesService.criarParaCadastro(request.novaIes())
            : iesService.obterParaCadastro(request.iesId(), request.chaveIes());
    funcionario.setIes(ies);
    UsuarioResponse usuario = salvar(funcionario);
    return new FuncionarioCadastroResponse(
        usuario.id(),
        usuario.email(),
        usuario.username(),
        usuario.tipo(),
        criouIes ? ies.getChaveVinculo() : null);
  }

  @Transactional(readOnly = true)
  public LoginResult autenticar(LoginRequest request) {
    String username = request.username().trim();
    Usuario usuario =
        usuarioRepository.findByUsername(username).orElseThrow(AuthService::credenciaisInvalidas);
    if (!passwordEncoder.matches(request.senha(), usuario.getSenha())) {
      throw credenciaisInvalidas();
    }
    return new LoginResult(toResponse(usuario), jwtService.createToken(usuario));
  }

  private UsuarioResponse salvar(Usuario usuario) {
    try {
      Usuario salvo =
          switch (usuario) {
            case Estudante estudante -> estudanteRepository.saveAndFlush(estudante);
            case Funcionario funcionario -> funcionarioRepository.saveAndFlush(funcionario);
            default -> throw new IllegalStateException("Tipo de usuário não suportado.");
          };
      return toResponse(salvo);
    } catch (DataIntegrityViolationException exception) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "Já existe um cadastro com um dos valores únicos informados.",
          exception);
    }
  }

  private void validarIdadeMinima(LocalDate nascimento) {
    if (nascimento.plusYears(IDADE_MINIMA_DO_ESTUDANTE).isAfter(LocalDate.now(clock))) {
      throw new CampoInvalidoException(
          HttpStatus.BAD_REQUEST, "nascimento", "É preciso ter 18 anos ou mais para usar o Seed.");
    }
  }

  private void validarUsernameDisponivel(String username) {
    if (usuarioRepository.existsByUsername(username.trim())) {
      throw new CampoInvalidoException(
          HttpStatus.CONFLICT, "username", "Este usuário já está em uso.");
    }
  }

  private void validarEmailDisponivel(String emailRecebido) {
    String email = normalizarEmail(emailRecebido);
    if (usuarioRepository.existsByEmailIgnoreCase(email)) {
      throw new CampoInvalidoException(
          HttpStatus.CONFLICT, "email", "Este e-mail já está cadastrado.");
    }
  }

  private void preencherCamposComuns(
      Usuario usuario, String email, String username, String senha, TipoUsuario tipo) {
    usuario.setEmail(normalizarEmail(email));
    usuario.setUsername(username.trim());
    usuario.setSenha(passwordEncoder.encode(senha));
    usuario.setTipo(tipo);
    usuario.setToken(UUID.randomUUID());
  }

  private void registrarAceiteDoAviso(Usuario usuario, String versao) {
    usuario.setVersaoAvisoPrivacidade(versao);
    usuario.setAceitePrivacidadeEm(OffsetDateTime.now(clock));
  }

  private static String normalizarEmail(String email) {
    return email.trim().toLowerCase(Locale.ROOT);
  }

  private static UsuarioResponse toResponse(Usuario usuario) {
    return new UsuarioResponse(
        usuario.getId(), usuario.getEmail(), usuario.getUsername(), usuario.getTipo());
  }

  private static ResponseStatusException credenciaisInvalidas() {
    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Username ou senha inválidos.");
  }

  public record LoginResult(UsuarioResponse usuario, String jwt) {}
}
