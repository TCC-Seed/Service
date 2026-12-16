package com.tccseed.tcc_seed.service.formulariopersonalizado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.FormularioRequest;
import com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.FormularioResponse;
import com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.PerguntaFormularioRequest;
import com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.FormularioResumoResponse;
import com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.RespostaStatusProjection;
import com.tccseed.tcc_seed.domain.entity.Estudante;
import com.tccseed.tcc_seed.domain.entity.FormularioPergunta;
import com.tccseed.tcc_seed.domain.entity.FormularioPersonalizado;
import com.tccseed.tcc_seed.domain.entity.Funcionario;
import com.tccseed.tcc_seed.domain.entity.Ies;
import com.tccseed.tcc_seed.domain.entity.PerguntaFormularioPersonalizado;
import com.tccseed.tcc_seed.domain.enums.TipoPergunta;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.FormularioPerguntaRepository;
import com.tccseed.tcc_seed.repository.FormularioPersonalizadoRepository;
import com.tccseed.tcc_seed.repository.FuncionarioRepository;
import com.tccseed.tcc_seed.repository.RespostaFormularioPersonalizadoRepository;
import com.tccseed.tcc_seed.service.auditoria.AuditoriaService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class FormularioPersonalizadoServiceTest {
  private static final String TOKEN = "10000000-0000-4000-8000-000000000006";

  @Mock FormularioPersonalizadoRepository formularioRepository;
  @Mock FormularioPerguntaRepository vinculoRepository;
  @Mock RespostaFormularioPersonalizadoRepository respostaRepository;
  @Mock FuncionarioRepository funcionarioRepository;
  @Mock EstudanteRepository estudanteRepository;
  @Mock PerguntaFormularioPersonalizadoService perguntaService;
  @Mock AuditoriaService auditoriaService;

  @Mock Clock clock;

  @InjectMocks FormularioPersonalizadoService service;

  private Funcionario funcionario;

  @BeforeEach
  void setUp() {
    lenient().when(clock.instant()).thenReturn(Instant.parse("2026-12-13T15:00:00Z"));
    lenient().when(clock.getZone()).thenReturn(ZoneId.of("America/Sao_Paulo"));
    Ies ies = new Ies();
    ies.setId(9L);
    funcionario = new Funcionario();
    funcionario.setIes(ies);
  }

  @Test
  void funcionarioDeOutraIesRecebe404() {
    permitirFuncionario();
    when(formularioRepository.findDetailedByIdAndIesId(22L, 9L)).thenReturn(Optional.empty());

    ResponseStatusException exception = assertThrows(
        ResponseStatusException.class, () -> service.buscarFuncionario(22L, TOKEN));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void alterarPerguntasDeFormularioRespondidoRetorna409() {
    permitirFuncionario();
    FormularioPersonalizado formulario = new FormularioPersonalizado();
    formulario.setId(22L);
    PerguntaFormularioPersonalizado perguntaAtual = pergunta(1L, "Pergunta atual");
    PerguntaFormularioPersonalizado perguntaNova = pergunta(2L, "Pergunta nova");
    formulario.setIes(funcionario.getIes());
    when(formularioRepository.findDetailedByIdAndIesId(22L, 9L)).thenReturn(Optional.of(formulario));
    when(perguntaService.resolvePerguntas(any())).thenReturn(List.of(perguntaNova));
    when(vinculoRepository.findVinculosByFormularioId(22L)).thenReturn(List.of(vinculo(perguntaAtual, TipoPergunta.TEXTO, 0)));
    when(respostaRepository.existsByFormularioId(22L)).thenReturn(true);
    FormularioRequest request = new FormularioRequest("Novo título", List.of(new PerguntaFormularioRequest("Pergunta nova")));

    ResponseStatusException exception = assertThrows(
        ResponseStatusException.class, () -> service.atualizar(22L, request, TOKEN));

    assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
  }

  @Test
  void perguntaExistenteNormalizadaEReutilizada() {
    permitirFuncionario();
    PerguntaFormularioPersonalizado existente = pergunta(44L, "Pergunta já cadastrada");
    when(perguntaService.resolvePerguntas(any())).thenReturn(List.of(existente));
    when(formularioRepository.save(any(FormularioPersonalizado.class)))
        .thenAnswer(invocation -> {
          FormularioPersonalizado salvo = invocation.getArgument(0);
          salvo.setId(22L);
          return salvo;
        });
    FormularioRequest request = new FormularioRequest(
        "Pesquisa", List.of(new PerguntaFormularioRequest("  PERGUNTA JÁ CADASTRADA  ")));

    var response = service.criar(request, TOKEN);

    assertEquals(44L, response.perguntas().getFirst().id());
    verify(perguntaService).resolvePerguntas(any());
    verify(vinculoRepository).save(any(FormularioPergunta.class));
    InOrder ordem = inOrder(auditoriaService, perguntaService, formularioRepository, vinculoRepository);
    ordem.verify(auditoriaService).identificarUsuario(funcionario);
    ordem.verify(perguntaService).resolvePerguntas(any());
    ordem.verify(formularioRepository).save(any(FormularioPersonalizado.class));
    ordem.verify(vinculoRepository).save(any(FormularioPergunta.class));
  }

  @Test
  void listarFuncionarioRetornaPaginaERejeitaPaginacaoInvalida() {
    permitirFuncionario();
    when(formularioRepository.findResumosByIesId(any(), any()))
        .thenReturn(org.springframework.data.domain.Page.empty());

    assertEquals(0, service.listarFuncionario(TOKEN, 0, 10).getTotalElements());
    assertEquals(HttpStatus.BAD_REQUEST, assertThrows(
        ResponseStatusException.class, () -> service.listarFuncionario(TOKEN, 0, 101)).getStatusCode());
  }

  @Test
  void tokensDeFuncionarioInvalidosOuAusentesRetornam404() {
    ResponseStatusException malformed = assertThrows(
        ResponseStatusException.class, () -> service.listarFuncionario("token-invalido", 0, 10));
    assertEquals(HttpStatus.NOT_FOUND, malformed.getStatusCode());

    when(funcionarioRepository.findByToken(UUID.fromString(TOKEN))).thenReturn(Optional.empty());
    ResponseStatusException missing = assertThrows(
        ResponseStatusException.class, () -> service.listarFuncionario(TOKEN, 0, 10));
    assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode());
  }

  @Test
  void atualizarSemMudancaDePerguntasMantemVinculosExistentes() {
    permitirFuncionario();
    FormularioPersonalizado formulario = new FormularioPersonalizado();
    formulario.setId(22L);
    formulario.setTitulo("Anterior");
    PerguntaFormularioPersonalizado pergunta = pergunta(1L, "Atual");
    when(formularioRepository.findDetailedByIdAndIesId(22L, 9L)).thenReturn(Optional.of(formulario));
    when(perguntaService.resolvePerguntas(any())).thenReturn(List.of(pergunta));
    when(vinculoRepository.findVinculosByFormularioId(22L)).thenReturn(List.of(vinculo(pergunta, TipoPergunta.TEXTO, null)));

    var result = service.atualizar(
        22L, new FormularioRequest("  Novo título  ", List.of(new PerguntaFormularioRequest("Atual"))), TOKEN);

    assertEquals("Novo título", result.titulo());
    verify(vinculoRepository, never()).deleteByFormularioId(22L);
    verify(respostaRepository, never()).existsByFormularioId(22L);
  }

  @Test
  void atualizarSemRespostasSubstituiPerguntas() {
    permitirFuncionario();
    FormularioPersonalizado formulario = new FormularioPersonalizado();
    formulario.setId(22L);
    PerguntaFormularioPersonalizado atual = pergunta(1L, "Antiga");
    PerguntaFormularioPersonalizado nova = pergunta(2L, "Nova");
    when(formularioRepository.findDetailedByIdAndIesId(22L, 9L)).thenReturn(Optional.of(formulario));
    when(perguntaService.resolvePerguntas(any())).thenReturn(List.of(nova));
    when(vinculoRepository.findVinculosByFormularioId(22L)).thenReturn(List.of(vinculo(atual, TipoPergunta.TEXTO, 0)));
    when(respostaRepository.existsByFormularioId(22L)).thenReturn(false);

    var result = service.atualizar(
        22L, new FormularioRequest("Pesquisa", List.of(new PerguntaFormularioRequest("Nova"))), TOKEN);

    assertEquals(2L, result.perguntas().getFirst().id());
    verify(vinculoRepository).deleteByFormularioId(22L);
    verify(vinculoRepository).save(any(FormularioPergunta.class));
    InOrder ordem = inOrder(auditoriaService, perguntaService, vinculoRepository);
    ordem.verify(auditoriaService).identificarUsuario(funcionario);
    ordem.verify(perguntaService).resolvePerguntas(any());
    ordem.verify(vinculoRepository).deleteByFormularioId(22L);
    ordem.verify(vinculoRepository).save(any(FormularioPergunta.class));
  }

  @Test
  void criarGuardaOTipoEAOrdemDasPerguntas() {
    permitirFuncionario();
    PerguntaFormularioPersonalizado texto = pergunta(50L, "O que mudaria?");
    PerguntaFormularioPersonalizado escala = pergunta(8L, "Como foi a semana?");
    when(perguntaService.resolvePerguntas(any())).thenReturn(List.of(texto, escala));
    when(formularioRepository.save(any(FormularioPersonalizado.class)))
        .thenAnswer(invocation -> {
          FormularioPersonalizado salvo = invocation.getArgument(0);
          salvo.setId(22L);
          return salvo;
        });

    FormularioResponse response =
        service.criar(
            new FormularioRequest(
                "Pesquisa",
                List.of(
                    new PerguntaFormularioRequest("O que mudaria?", null),
                    new PerguntaFormularioRequest("Como foi a semana?", TipoPergunta.ESCALA))),
            TOKEN);

    assertEquals(List.of(50L, 8L), response.perguntas().stream().map(p -> p.id()).toList());
    assertEquals(
        List.of(TipoPergunta.TEXTO, TipoPergunta.ESCALA),
        response.perguntas().stream().map(p -> p.tipo()).toList());
    var vinculos = org.mockito.ArgumentCaptor.forClass(FormularioPergunta.class);
    verify(vinculoRepository, times(2)).save(vinculos.capture());
    assertEquals(
        List.of(0, 1), vinculos.getAllValues().stream().map(FormularioPergunta::getPosicao).toList());
    assertEquals(TipoPergunta.ESCALA, vinculos.getAllValues().get(1).getTipo());
  }

  @Test
  void buscarDevolveAsPerguntasNaOrdemGuardadaEAsAntigasPeloId() {
    permitirFuncionario();
    FormularioPersonalizado formulario = new FormularioPersonalizado();
    formulario.setId(22L);
    formulario.setTitulo("Pesquisa");
    formulario.setVinculos(
        new java.util.ArrayList<>(
            List.of(
                vinculo(pergunta(1L, "Primeira criada"), TipoPergunta.TEXTO, 1),
                vinculo(pergunta(9L, "Sem posição"), TipoPergunta.TEXTO, null),
                vinculo(pergunta(5L, "Segunda criada"), TipoPergunta.ESCALA, 0))));
    when(formularioRepository.findDetailedByIdAndIesId(22L, 9L)).thenReturn(Optional.of(formulario));

    FormularioResponse response = service.buscarFuncionario(22L, TOKEN);

    assertEquals(List.of(5L, 1L, 9L), response.perguntas().stream().map(p -> p.id()).toList());
    assertEquals(TipoPergunta.ESCALA, response.perguntas().getFirst().tipo());
  }

  @Test
  void trocarSoOTipoDeUmaPerguntaRespondidaRetorna409() {
    permitirFuncionario();
    FormularioPersonalizado formulario = new FormularioPersonalizado();
    formulario.setId(22L);
    PerguntaFormularioPersonalizado pergunta = pergunta(1L, "Como foi?");
    when(formularioRepository.findDetailedByIdAndIesId(22L, 9L)).thenReturn(Optional.of(formulario));
    when(perguntaService.resolvePerguntas(any())).thenReturn(List.of(pergunta));
    when(vinculoRepository.findVinculosByFormularioId(22L))
        .thenReturn(List.of(vinculo(pergunta, TipoPergunta.TEXTO, 0)));
    when(respostaRepository.existsByFormularioId(22L)).thenReturn(true);
    FormularioRequest request =
        new FormularioRequest(
            "Pesquisa", List.of(new PerguntaFormularioRequest("Como foi?", TipoPergunta.ESCALA)));

    ResponseStatusException exception =
        assertThrows(ResponseStatusException.class, () -> service.atualizar(22L, request, TOKEN));

    assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
  }

  @Test
  void reordenarSemRespostasRegravaAsPosicoes() {
    permitirFuncionario();
    FormularioPersonalizado formulario = new FormularioPersonalizado();
    formulario.setId(22L);
    PerguntaFormularioPersonalizado a = pergunta(1L, "A");
    PerguntaFormularioPersonalizado b = pergunta(2L, "B");
    when(formularioRepository.findDetailedByIdAndIesId(22L, 9L)).thenReturn(Optional.of(formulario));
    when(perguntaService.resolvePerguntas(any())).thenReturn(List.of(b, a));
    when(vinculoRepository.findVinculosByFormularioId(22L))
        .thenReturn(List.of(vinculo(a, TipoPergunta.TEXTO, 0), vinculo(b, TipoPergunta.TEXTO, 1)));
    when(respostaRepository.existsByFormularioId(22L)).thenReturn(false);

    FormularioResponse response =
        service.atualizar(
            22L,
            new FormularioRequest(
                "Pesquisa",
                List.of(new PerguntaFormularioRequest("B"), new PerguntaFormularioRequest("A"))),
            TOKEN);

    assertEquals(List.of(2L, 1L), response.perguntas().stream().map(p -> p.id()).toList());
    verify(vinculoRepository).deleteByFormularioId(22L);
  }

  @Test
  void excluirFormularioDaIesOuRetorna404() {
    permitirFuncionario();
    FormularioPersonalizado formulario = new FormularioPersonalizado();
    when(formularioRepository.findByIdAndIesId(22L, 9L)).thenReturn(Optional.of(formulario));

    service.excluir(22L, TOKEN);
    verify(formularioRepository).delete(formulario);
    InOrder ordem = inOrder(auditoriaService, formularioRepository);
    ordem.verify(auditoriaService).identificarUsuario(funcionario);
    ordem.verify(formularioRepository).delete(formulario);

    when(formularioRepository.findByIdAndIesId(22L, 9L)).thenReturn(Optional.empty());
    ResponseStatusException exception = assertThrows(
        ResponseStatusException.class, () -> service.excluir(22L, TOKEN));
    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void listarEstudanteSemResumosOuSemTentativasRetornaNaoRespondido() {
    Estudante estudante = estudante();
    when(estudanteRepository.findByToken(UUID.fromString(TOKEN))).thenReturn(Optional.of(estudante));
    when(formularioRepository.listarResumosByIesId(9L)).thenReturn(List.of());
    assertEquals(List.of(), service.listarEstudante(TOKEN));
    verify(respostaRepository, never()).findLatestCandidates(any(), any());

    var resumo = new FormularioResumoResponse(22L, "Pesquisa", 2L, "nao_respondido");
    when(formularioRepository.listarResumosByIesId(9L)).thenReturn(List.of(resumo));
    when(respostaRepository.findLatestCandidates(7L, List.of(22L))).thenReturn(List.of());
    assertEquals("nao_respondido", service.listarEstudante(TOKEN).getFirst().statusResposta());
  }

  @Test
  void listarEstudanteCalculaStatusDeRespostaMaisRecente() {
    Estudante estudante = estudante();
    when(estudanteRepository.findByToken(UUID.fromString(TOKEN))).thenReturn(Optional.of(estudante));
    var r1 = new FormularioResumoResponse(22L, "Completo", 2L, "indefinido");
    var r2 = new FormularioResumoResponse(23L, "Parcial", 3L, "indefinido");
    var r3 = new FormularioResumoResponse(24L, "Sem perguntas", 0L, "indefinido");
    when(formularioRepository.listarResumosByIesId(9L)).thenReturn(List.of(r1, r2, r3));
    when(respostaRepository.findLatestCandidates(7L, List.of(22L, 23L, 24L)))
        .thenReturn(List.of(resposta(101L, 22L), resposta(102L, 23L), resposta(103L, 24L)));
    when(respostaRepository.countRespondidasPorFormulario(List.of(101L, 102L, 103L)))
        .thenReturn(List.of(new RespostaStatusProjection(101L, 2L), new RespostaStatusProjection(102L, 1L)));

    var result = service.listarEstudante(TOKEN);

    assertEquals(List.of("preenchido", "incompleto", "incompleto"), result.stream().map(FormularioResumoResponse::statusResposta).toList());
  }

  @Test
  void tokenDeEstudanteInvalidoRetorna404() {
    ResponseStatusException exception = assertThrows(
        ResponseStatusException.class, () -> service.listarEstudante("token-invalido"));
    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void encerrarMarcaAHoraUmaVezSoEDeixaDeAceitarRespostas() {
    permitirFuncionario();
    FormularioPersonalizado formulario = new FormularioPersonalizado();
    formulario.setId(22L);
    formulario.setTitulo("Provas");
    when(formularioRepository.findDetailedByIdAndIesId(22L, 9L)).thenReturn(Optional.of(formulario));

    FormularioResponse resposta = service.encerrar(22L, TOKEN);

    assertEquals(LocalDateTime.of(2026, 12, 13, 12, 0), formulario.getEncerradoEm());
    assertFalse(resposta.aceitaRespostas());
    formulario.setEncerradoEm(LocalDateTime.of(2026, 12, 1, 8, 0));
    service.encerrar(22L, TOKEN);
    assertEquals(LocalDateTime.of(2026, 12, 1, 8, 0), formulario.getEncerradoEm());
    verify(auditoriaService, times(2)).identificarUsuario(funcionario);
  }

  @Test
  void criarComPrazoPassadoRetorna400() {
    permitirFuncionario();

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () ->
                service.criar(
                    new FormularioRequest(
                        "Provas",
                        List.of(new PerguntaFormularioRequest("Como foi?")),
                        LocalDate.of(2026, 12, 12)),
                    TOKEN));

    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    verify(formularioRepository, never()).save(any());
  }

  @Test
  void listaTrazOPrazoEQuemNaoAceitaMaisRespostas() {
    permitirFuncionario();
    when(formularioRepository.findResumosByIesId(eq(9L), any()))
        .thenReturn(
            new PageImpl<>(
                List.of(
                    new FormularioResumoResponse(1L, "Aberto", 2, LocalDate.of(2026, 12, 13), null),
                    new FormularioResumoResponse(2L, "Vencido", 2, LocalDate.of(2026, 12, 12), null),
                    new FormularioResumoResponse(
                        3L, "Encerrado", 2, null, LocalDateTime.of(2026, 12, 10, 9, 0)))));

    List<FormularioResumoResponse> resumos =
        service.listarFuncionario(TOKEN, 0, 20).getContent();

    assertEquals(List.of(true, false, false), resumos.stream().map(FormularioResumoResponse::aceitaRespostas).toList());
    assertEquals(LocalDate.of(2026, 12, 13), resumos.getFirst().prazo());
  }

  private void permitirFuncionario() {
    when(funcionarioRepository.findByToken(UUID.fromString(TOKEN))).thenReturn(Optional.of(funcionario));
  }

  private Estudante estudante() {
    Estudante estudante = new Estudante();
    estudante.setId(7L);
    estudante.setIes(funcionario.getIes());
    return estudante;
  }

  private com.tccseed.tcc_seed.domain.entity.RespostaFormularioPersonalizado resposta(
      Long respostaId, Long formularioId) {
    FormularioPersonalizado formulario = new FormularioPersonalizado();
    formulario.setId(formularioId);
    var resposta = new com.tccseed.tcc_seed.domain.entity.RespostaFormularioPersonalizado();
    resposta.setId(respostaId);
    resposta.setFormulario(formulario);
    return resposta;
  }

  private FormularioPergunta vinculo(
      PerguntaFormularioPersonalizado pergunta, TipoPergunta tipo, Integer posicao) {
    FormularioPergunta vinculo = new FormularioPergunta();
    vinculo.setPergunta(pergunta);
    vinculo.setTipo(tipo);
    vinculo.setPosicao(posicao);
    return vinculo;
  }

  private PerguntaFormularioPersonalizado pergunta(Long id, String enunciado) {
    PerguntaFormularioPersonalizado pergunta = new PerguntaFormularioPersonalizado();
    pergunta.setId(id);
    pergunta.setEnunciado(enunciado);
    return pergunta;
  }
}
