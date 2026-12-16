package com.tccseed.tcc_seed.service.formulariopersonalizado;

import com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.FormularioRequest;
import com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.FormularioResponse;
import com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.FormularioResumoResponse;
import com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.PerguntaFormularioRequest;
import com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.PerguntaFormularioResponse;
import com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.RespostaStatusProjection;
import com.tccseed.tcc_seed.domain.entity.Estudante;
import com.tccseed.tcc_seed.domain.entity.FormularioPergunta;
import com.tccseed.tcc_seed.domain.entity.FormularioPersonalizado;
import com.tccseed.tcc_seed.domain.entity.Funcionario;
import com.tccseed.tcc_seed.domain.entity.PerguntaFormularioPersonalizado;
import com.tccseed.tcc_seed.domain.entity.id.FormularioPerguntaId;
import com.tccseed.tcc_seed.domain.enums.TipoPergunta;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.FormularioPerguntaRepository;
import com.tccseed.tcc_seed.repository.FormularioPersonalizadoRepository;
import com.tccseed.tcc_seed.repository.FuncionarioRepository;
import com.tccseed.tcc_seed.repository.RespostaFormularioPersonalizadoRepository;
import com.tccseed.tcc_seed.service.auditoria.AuditoriaService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional
public class FormularioPersonalizadoService {
  private static final Comparator<FormularioPergunta> EM_ORDEM =
      Comparator.comparing(
              FormularioPergunta::getPosicao, Comparator.nullsLast(Comparator.naturalOrder()))
          .thenComparing(v -> v.getPergunta().getId());

  private final FormularioPersonalizadoRepository formularioRepository;
  private final FormularioPerguntaRepository vinculoRepository;
  private final PerguntaFormularioPersonalizadoService perguntaService;
  private final RespostaFormularioPersonalizadoRepository respostaRepository;
  private final FuncionarioRepository funcionarioRepository;
  private final EstudanteRepository estudanteRepository;
  private final AuditoriaService auditoriaService;
  private final Clock clock;

  public FormularioResponse criar(FormularioRequest request, String token) {
    Funcionario funcionario = funcionario(token);
    auditoriaService.identificarUsuario(funcionario);
    List<PerguntaFormularioPersonalizado> perguntas =
        perguntaService.resolvePerguntas(request.perguntas());
    FormularioPersonalizado formulario = new FormularioPersonalizado();
    formulario.setTitulo(request.titulo().trim());
    formulario.setPrazo(prazoValido(request.prazo(), null));
    formulario.setIes(funcionario.getIes());
    formulario.setCriadoEm(LocalDateTime.now());
    formulario = formularioRepository.save(formulario);
    return resposta(formulario, salvarVinculos(formulario, perguntas, tipos(request)));
  }

  @Transactional(readOnly = true)
  public Page<FormularioResumoResponse> listarFuncionario(String token, int page, int size) {
    Long iesId = funcionario(token).getIes().getId();
    LocalDate hoje = hoje();
    return formularioRepository
        .findResumosByIesId(iesId, pageable(page, size))
        .map(resumo -> resumo.noDia(resumo.statusResposta(), hoje));
  }

  @Transactional(readOnly = true)
  public FormularioResponse buscarFuncionario(Long id, String token) {
    FormularioPersonalizado formulario =
        formularioDetalhado(id, funcionario(token).getIes().getId());
    return resposta(formulario, formulario.getVinculos());
  }

  public FormularioResponse atualizar(Long id, FormularioRequest request, String token) {
    Funcionario funcionario = funcionario(token);
    auditoriaService.identificarUsuario(funcionario);
    Long iesId = funcionario.getIes().getId();
    FormularioPersonalizado formulario = formularioDetalhado(id, iesId);
    List<PerguntaFormularioPersonalizado> novas =
        perguntaService.resolvePerguntas(request.perguntas());
    List<TipoPergunta> tipos = tipos(request);
    List<FormularioPergunta> atuais = vinculoRepository.findVinculosByFormularioId(id);
    List<String> atuaisEmOrdem =
        atuais.stream().map(v -> chave(v.getPergunta().getId(), v.getTipo())).toList();
    List<String> novasEmOrdem = new ArrayList<>();
    for (int i = 0; i < novas.size(); i++) {
      novasEmOrdem.add(chave(novas.get(i).getId(), tipos.get(i)));
    }
    boolean mudouPerguntas = !atuaisEmOrdem.equals(novasEmOrdem);
    if (mudouPerguntas && respostaRepository.existsByFormularioId(id)) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "Não é possível alterar as perguntas de um formulário que já possui respostas.");
    }
    formulario.setTitulo(request.titulo().trim());
    formulario.setPrazo(prazoValido(request.prazo(), formulario.getPrazo()));
    if (!mudouPerguntas) {
      return resposta(formulario, atuais);
    }
    vinculoRepository.deleteByFormularioId(id);
    return resposta(formulario, salvarVinculos(formulario, novas, tipos));
  }

  public FormularioResponse encerrar(Long id, String token) {
    Funcionario funcionario = funcionario(token);
    auditoriaService.identificarUsuario(funcionario);
    FormularioPersonalizado formulario = formularioDetalhado(id, funcionario.getIes().getId());
    if (formulario.getEncerradoEm() == null) {
      formulario.setEncerradoEm(LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS));
    }
    return resposta(formulario, formulario.getVinculos());
  }

  public void excluir(Long id, String token) {
    Funcionario funcionario = funcionario(token);
    auditoriaService.identificarUsuario(funcionario);
    Long iesId = funcionario.getIes().getId();
    FormularioPersonalizado formulario =
        formularioRepository
            .findByIdAndIesId(id, iesId)
            .orElseThrow(() -> naoEncontrado("Formulário não encontrado."));
    formularioRepository.delete(formulario);
  }

  @Transactional(readOnly = true)
  public FormularioResponse buscarEstudante(Long id, String token) {
    Estudante estudante = estudante(token);
    FormularioPersonalizado formulario = formularioDetalhado(id, estudante.getIes().getId());
    return resposta(formulario, formulario.getVinculos());
  }

  @Transactional(readOnly = true)
  public List<FormularioResumoResponse> listarEstudante(String token) {
    Estudante estudante = estudante(token);
    LocalDate hoje = hoje();
    List<FormularioResumoResponse> resumos =
        formularioRepository.listarResumosByIesId(estudante.getIes().getId()).stream()
            .map(resumo -> resumo.noDia(resumo.statusResposta(), hoje))
            .toList();
    if (resumos.isEmpty()) {
      return resumos;
    }
    List<Long> formularioIds = resumos.stream().map(FormularioResumoResponse::id).toList();
    var tentativas = respostaRepository.findLatestCandidates(estudante.getId(), formularioIds);
    Map<Long, Long> maisRecentes = new LinkedHashMap<>();
    for (var tentativa : tentativas) {
      maisRecentes.putIfAbsent(tentativa.getFormulario().getId(), tentativa.getId());
    }
    if (maisRecentes.isEmpty()) {
      return resumos;
    }
    List<RespostaStatusProjection> status =
        respostaRepository.countRespondidasPorFormulario(new ArrayList<>(maisRecentes.values()));
    Map<Long, Long> respondidas = new LinkedHashMap<>();
    status.forEach(s -> respondidas.put(s.respostaId(), s.itensRespondidos()));
    return resumos.stream()
        .map(
            r -> {
              Long respostaId = maisRecentes.get(r.id());
              String situacao =
                  respostaId == null
                      ? "nao_respondido"
                      : respondidas.getOrDefault(respostaId, 0L) >= r.quantidadePerguntas()
                              && r.quantidadePerguntas() > 0
                          ? "preenchido"
                          : "incompleto";
              return r.noDia(situacao, hoje);
            })
        .toList();
  }

  private List<FormularioPergunta> salvarVinculos(
      FormularioPersonalizado formulario,
      List<PerguntaFormularioPersonalizado> perguntas,
      List<TipoPergunta> tipos) {
    List<FormularioPergunta> vinculos = new ArrayList<>();
    for (int posicao = 0; posicao < perguntas.size(); posicao++) {
      PerguntaFormularioPersonalizado pergunta = perguntas.get(posicao);
      FormularioPergunta vinculo = new FormularioPergunta();
      FormularioPerguntaId id = new FormularioPerguntaId();
      id.setIdFormularioPersonalizado(formulario.getId());
      id.setIdPergunta(pergunta.getId());
      vinculo.setId(id);
      vinculo.setFormulario(formulario);
      vinculo.setPergunta(pergunta);
      vinculo.setTipo(tipos.get(posicao));
      vinculo.setPosicao(posicao);
      vinculoRepository.save(vinculo);
      vinculos.add(vinculo);
    }
    return vinculos;
  }

  private static List<TipoPergunta> tipos(FormularioRequest request) {
    return request.perguntas().stream().map(PerguntaFormularioRequest::tipo).toList();
  }

  private static String chave(Long idPergunta, TipoPergunta tipo) {
    return idPergunta + ":" + tipo;
  }

  private FormularioPersonalizado formularioDetalhado(Long id, Long iesId) {
    return formularioRepository
        .findDetailedByIdAndIesId(id, iesId)
        .orElseThrow(() -> naoEncontrado("Formulário não encontrado."));
  }

  private FormularioResponse resposta(
      FormularioPersonalizado formulario, List<FormularioPergunta> vinculos) {
    return new FormularioResponse(
        formulario.getId(),
        formulario.getTitulo(),
        vinculos.stream()
            .sorted(EM_ORDEM)
            .map(
                v ->
                    new PerguntaFormularioResponse(
                        v.getPergunta().getId(), v.getPergunta().getEnunciado(), v.getTipo()))
            .toList(),
        formulario.getPrazo(),
        formulario.getEncerradoEm(),
        formulario.aceitaRespostas(hoje()));
  }

  private LocalDate prazoValido(LocalDate prazo, LocalDate atual) {
    if (prazo != null && !prazo.equals(atual) && prazo.isBefore(hoje())) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "O prazo não pode ser uma data passada.");
    }
    return prazo;
  }

  private LocalDate hoje() {
    return LocalDate.now(clock);
  }

  private Funcionario funcionario(String token) {
    try {
      return funcionarioRepository
          .findByToken(UUID.fromString(token))
          .orElseThrow(() -> naoEncontrado("Funcionário não encontrado."));
    } catch (IllegalArgumentException e) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Funcionário não encontrado.", e);
    }
  }

  private Estudante estudante(String token) {
    try {
      return estudanteRepository
          .findByToken(UUID.fromString(token))
          .orElseThrow(() -> naoEncontrado("Estudante não encontrado."));
    } catch (IllegalArgumentException e) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Estudante não encontrado.", e);
    }
  }

  private PageRequest pageable(int page, int size) {
    if (page < 0 || size < 1 || size > 100) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Parâmetros de paginação inválidos.");
    }
    return PageRequest.of(page, size);
  }

  private ResponseStatusException naoEncontrado(String mensagem) {
    return new ResponseStatusException(HttpStatus.NOT_FOUND, mensagem);
  }
}
