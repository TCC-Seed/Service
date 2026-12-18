package com.tccseed.tcc_seed.service.formulariopersonalizado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.ItemRespostaRequest;
import com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.RespostaRequest;
import com.tccseed.tcc_seed.domain.entity.Estudante;
import com.tccseed.tcc_seed.domain.entity.FormularioPersonalizado;
import com.tccseed.tcc_seed.domain.entity.Funcionario;
import com.tccseed.tcc_seed.domain.entity.Ies;
import com.tccseed.tcc_seed.domain.entity.PerguntaFormularioPersonalizado;
import com.tccseed.tcc_seed.domain.entity.RespostaFormularioPersonalizado;
import com.tccseed.tcc_seed.domain.entity.ItemRespostaFormularioPersonalizado;
import com.tccseed.tcc_seed.domain.enums.TipoPergunta;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.FormularioPerguntaRepository;
import com.tccseed.tcc_seed.repository.FormularioPersonalizadoRepository;
import com.tccseed.tcc_seed.repository.FuncionarioRepository;
import com.tccseed.tcc_seed.repository.ItemRespostaFormularioPersonalizadoRepository;
import com.tccseed.tcc_seed.repository.PerguntaFormularioPersonalizadoRepository;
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
import org.mockito.stubbing.Answer;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RespostaFormularioPersonalizadoServiceTest {
  private static final String TOKEN = "10000000-0000-4000-8000-000000000006";

  @Mock EstudanteRepository estudanteRepository;
  @Mock FuncionarioRepository funcionarioRepository;
  @Mock FormularioPersonalizadoRepository formularioRepository;
  @Mock FormularioPerguntaRepository vinculoRepository;
  @Mock RespostaFormularioPersonalizadoRepository respostaRepository;
  @Mock ItemRespostaFormularioPersonalizadoRepository itemRepository;
  @Mock PerguntaFormularioPersonalizadoRepository perguntaRepository;
  @Mock FormularioPersonalizadoService formularioService;
  @Mock AuditoriaService auditoriaService;

  @Mock Clock clock;

  @InjectMocks RespostaFormularioPersonalizadoService service;

  private Estudante estudante;
  private FormularioPersonalizado formulario;

  @BeforeEach
  void setUp() {
    lenient().when(clock.instant()).thenReturn(Instant.parse("2026-12-13T15:00:00Z"));
    lenient().when(clock.getZone()).thenReturn(ZoneId.of("America/Sao_Paulo"));
    Ies ies = new Ies();
    ies.setId(9L);
    estudante = new Estudante();
    estudante.setId(7L);
    estudante.setIes(ies);
    formulario = new FormularioPersonalizado();
    formulario.setId(22L);
    formulario.setIes(ies);
  }

  @Test
  void criaRespostaComItensEIndicaSeEstaCompleta() {
    permitirAcessoEstudante();
    PerguntaFormularioPersonalizado pergunta = pergunta(3L, "Como foi?");
    when(vinculoRepository.findTipo(22L, 3L)).thenReturn(Optional.of(TipoPergunta.TEXTO));
    when(perguntaRepository.getReferenceById(3L)).thenReturn(pergunta);
    when(respostaRepository.save(any(RespostaFormularioPersonalizado.class)))
        .thenAnswer(
            (Answer<RespostaFormularioPersonalizado>)
                invocation -> {
                  RespostaFormularioPersonalizado resposta = invocation.getArgument(0);
                  resposta.setId(31L);
                  return resposta;
                });
    when(itemRepository.findWithPerguntasByRespostaIds(List.of(31L))).thenReturn(List.of());
    when(vinculoRepository.countByFormularioId(22L)).thenReturn(1L);

    var response = service.criar(22L, new RespostaRequest(List.of(new ItemRespostaRequest(3L, "Bem"))), TOKEN);

    assertEquals(31L, response.id());
    assertEquals(7L, response.idUsuario());
    assertNotNull(response.dataPreenchimento());
    assertFalse(response.preenchida());
    verify(itemRepository).save(any());
    InOrder ordem = inOrder(auditoriaService, respostaRepository, itemRepository);
    ordem.verify(auditoriaService).identificarUsuario(estudante);
    ordem.verify(respostaRepository).save(any(RespostaFormularioPersonalizado.class));
    ordem.verify(itemRepository).save(any());
  }

  @Test
  void tokenMalformadoRetorna404() {
    ResponseStatusException exception = assertThrows(
        ResponseStatusException.class,
        () -> service.criar(22L, new RespostaRequest(List.of()), "token-invalido"));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void estudanteAusenteRetorna404() {
    when(estudanteRepository.findByToken(UUID.fromString(TOKEN))).thenReturn(Optional.empty());

    ResponseStatusException exception = assertThrows(
        ResponseStatusException.class,
        () -> service.minhasRespostas(22L, TOKEN));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void formularioForaDoAcessoRetorna404() {
    when(estudanteRepository.findByToken(UUID.fromString(TOKEN))).thenReturn(Optional.of(estudante));
    when(formularioRepository.findForAccess(22L, 9L)).thenReturn(Optional.empty());

    ResponseStatusException exception = assertThrows(
        ResponseStatusException.class,
        () -> service.minhasRespostas(22L, TOKEN));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void respostaSemIdentificadorDaPerguntaRetorna400() {
    permitirAcessoEstudante();
    ResponseStatusException exception = assertThrows(
        ResponseStatusException.class,
        () -> service.criar(22L, new RespostaRequest(java.util.Arrays.asList((ItemRespostaRequest) null)), TOKEN));

    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    verify(respostaRepository, never()).save(any());
  }

  @Test
  void perguntaDuplicadaRetorna400() {
    permitirAcessoEstudante();
    RespostaRequest request = new RespostaRequest(
        List.of(new ItemRespostaRequest(3L, "A"), new ItemRespostaRequest(3L, "B")));
    when(vinculoRepository.findTipo(22L, 3L)).thenReturn(Optional.of(TipoPergunta.TEXTO));

    ResponseStatusException exception = assertThrows(
        ResponseStatusException.class, () -> service.criar(22L, request, TOKEN));

    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
  }

  @Test
  void perguntaQueNaoPertenceAoFormularioRetorna400() {
    permitirAcessoEstudante();
    when(vinculoRepository.findTipo(22L, 3L)).thenReturn(Optional.empty());

    ResponseStatusException exception = assertThrows(
        ResponseStatusException.class,
        () -> service.criar(22L, new RespostaRequest(List.of(new ItemRespostaRequest(3L, "A"))), TOKEN));

    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
  }

  @Test
  void escalaAceitaSoDeUmACincoEGuardaANotaSemEspacos() {
    permitirAcessoEstudante();
    PerguntaFormularioPersonalizado pergunta = pergunta(3L, "Como foi a semana?");
    when(vinculoRepository.findTipo(22L, 3L)).thenReturn(Optional.of(TipoPergunta.ESCALA));
    when(perguntaRepository.getReferenceById(3L)).thenReturn(pergunta);
    when(respostaRepository.save(any(RespostaFormularioPersonalizado.class)))
        .thenAnswer(
            (Answer<RespostaFormularioPersonalizado>)
                invocation -> {
                  RespostaFormularioPersonalizado resposta = invocation.getArgument(0);
                  resposta.setId(31L);
                  return resposta;
                });
    when(itemRepository.findWithPerguntasByRespostaIds(List.of(31L))).thenReturn(List.of());
    when(vinculoRepository.countByFormularioId(22L)).thenReturn(1L);

    service.criar(22L, new RespostaRequest(List.of(new ItemRespostaRequest(3L, " 4 "))), TOKEN);

    var item = org.mockito.ArgumentCaptor.forClass(ItemRespostaFormularioPersonalizado.class);
    verify(itemRepository).save(item.capture());
    assertEquals("4", item.getValue().getResposta());
  }

  @Test
  void escalaForaDeUmACincoRetorna400() {
    permitirAcessoEstudante();
    when(vinculoRepository.findTipo(22L, 3L)).thenReturn(Optional.of(TipoPergunta.ESCALA));

    for (String invalida : List.of("0", "6", "3.5", "Bom", "12")) {
      ResponseStatusException exception =
          assertThrows(
              ResponseStatusException.class,
              () ->
                  service.criar(
                      22L,
                      new RespostaRequest(List.of(new ItemRespostaRequest(3L, invalida))),
                      TOKEN));
      assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode(), invalida);
    }
    verify(respostaRepository, never()).save(any());
  }

  @Test
  void escalaEmBrancoContaComoSemResposta() {
    permitirAcessoEstudante();
    PerguntaFormularioPersonalizado pergunta = pergunta(3L, "Como foi a semana?");
    when(vinculoRepository.findTipo(22L, 3L)).thenReturn(Optional.of(TipoPergunta.ESCALA));
    when(perguntaRepository.getReferenceById(3L)).thenReturn(pergunta);
    when(respostaRepository.save(any(RespostaFormularioPersonalizado.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(itemRepository.findWithPerguntasByRespostaIds(any())).thenReturn(List.of());
    lenient().when(vinculoRepository.countByFormularioId(22L)).thenReturn(1L);

    service.criar(22L, new RespostaRequest(List.of(new ItemRespostaRequest(3L, "  "))), TOKEN);

    var item = org.mockito.ArgumentCaptor.forClass(ItemRespostaFormularioPersonalizado.class);
    verify(itemRepository).save(item.capture());
    assertEquals("  ", item.getValue().getResposta());
  }

  @Test
  void listarRespostasVazioNaoConsultaItens() {
    permitirAcessoEstudante();
    when(respostaRepository.findByFormularioAndUsuario(22L, 7L)).thenReturn(List.of());

    var response = service.minhasRespostas(22L, TOKEN);

    assertTrue(response.isEmpty());
    verify(itemRepository, never()).findWithPerguntasByRespostaIds(anyList());
  }

  @Test
  void atualizaRespostaPropriaApagandoItensAntigos() {
    permitirAcessoEstudante();
    RespostaFormularioPersonalizado resposta = resposta(41L);
    PerguntaFormularioPersonalizado pergunta = pergunta(3L, "Como foi?");
    when(respostaRepository.findOwned(41L, 22L, 7L)).thenReturn(Optional.of(resposta));
    when(vinculoRepository.findTipo(22L, 3L)).thenReturn(Optional.of(TipoPergunta.TEXTO));
    when(perguntaRepository.getReferenceById(3L)).thenReturn(pergunta);
    when(itemRepository.findWithPerguntasByRespostaIds(List.of(41L))).thenReturn(List.of());
    when(vinculoRepository.countByFormularioId(22L)).thenReturn(1L);

    var result = service.atualizarMinhaResposta(
        22L, 41L, new RespostaRequest(List.of(new ItemRespostaRequest(3L, "Resposta"))), TOKEN);

    assertEquals(41L, result.id());
    verify(itemRepository).deleteByRespostaFormularioId(41L);
    verify(itemRepository).save(any());
    InOrder ordem = inOrder(auditoriaService, itemRepository);
    ordem.verify(auditoriaService).identificarUsuario(estudante);
    ordem.verify(itemRepository).deleteByRespostaFormularioId(41L);
    ordem.verify(itemRepository).save(any());
  }

  @Test
  void atualizarRespostaDeOutraPessoaRetorna404() {
    permitirAcessoEstudante();
    when(respostaRepository.findOwned(41L, 22L, 7L)).thenReturn(Optional.empty());

    ResponseStatusException exception = assertThrows(
        ResponseStatusException.class,
        () -> service.atualizarMinhaResposta(22L, 41L, new RespostaRequest(List.of()), TOKEN));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void excluiRespostaPropria() {
    permitirAcessoEstudante();
    RespostaFormularioPersonalizado resposta = resposta(41L);
    when(respostaRepository.findOwned(41L, 22L, 7L)).thenReturn(Optional.of(resposta));

    service.excluirMinhaResposta(22L, 41L, TOKEN);

    verify(respostaRepository).delete(resposta);
    InOrder ordem = inOrder(auditoriaService, respostaRepository);
    ordem.verify(auditoriaService).identificarUsuario(estudante);
    ordem.verify(respostaRepository).delete(resposta);
  }

  @Test
  void funcionarioApagaTodasAsRespostasDoFormularioDaPropriaIes() {
    Funcionario funcionario = funcionarioDaIes();
    when(formularioRepository.findForAccess(22L, 9L)).thenReturn(Optional.of(formulario));

    service.apagarRespostas(22L, TOKEN);

    InOrder ordem = inOrder(auditoriaService, respostaRepository);
    ordem.verify(auditoriaService).identificarUsuario(funcionario);
    ordem.verify(respostaRepository).deleteAllByFormularioId(22L);
  }

  @Test
  void naoApagaRespostasDeFormularioDeOutraIes() {
    funcionarioDaIes();
    when(formularioRepository.findForAccess(22L, 9L)).thenReturn(Optional.empty());

    ResponseStatusException exception =
        assertThrows(ResponseStatusException.class, () -> service.apagarRespostas(22L, TOKEN));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    verify(respostaRepository, never()).deleteAllByFormularioId(any());
  }

  @Test
  void estudanteNaoApagaRespostasDoFormulario() {
    when(funcionarioRepository.findByToken(UUID.fromString(TOKEN))).thenReturn(Optional.empty());

    ResponseStatusException exception =
        assertThrows(ResponseStatusException.class, () -> service.apagarRespostas(22L, TOKEN));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    verify(respostaRepository, never()).deleteAllByFormularioId(any());
  }

  private Funcionario funcionarioDaIes() {
    Funcionario funcionario = new Funcionario();
    funcionario.setId(5L);
    funcionario.setIes(formulario.getIes());
    when(funcionarioRepository.findByToken(UUID.fromString(TOKEN))).thenReturn(Optional.of(funcionario));
    return funcionario;
  }

  @Test
  void funcionarioInexistenteRetorna404() {
    when(funcionarioRepository.findByToken(UUID.fromString(TOKEN))).thenReturn(Optional.empty());

    ResponseStatusException exception = assertThrows(
        ResponseStatusException.class,
        () -> service.respostasDoFormulario(22L, TOKEN, 0, 10));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void paginacaoInvalidaRetorna400() {
    var funcionario = new com.tccseed.tcc_seed.domain.entity.Funcionario();
    funcionario.setIes(estudante.getIes());
    when(funcionarioRepository.findByToken(UUID.fromString(TOKEN))).thenReturn(Optional.of(funcionario));
    when(formularioService.buscarFuncionario(22L, TOKEN))
        .thenReturn(new com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.FormularioResponse(22L, "F", List.of()));
    ResponseStatusException exception = assertThrows(
        ResponseStatusException.class,
        () -> service.respostasDoFormulario(22L, TOKEN, -1, 10));

    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
  }

  @Test
  void funcionarioRecebePaginaMapeadaDeRespostas() {
    var funcionario = new com.tccseed.tcc_seed.domain.entity.Funcionario();
    funcionario.setIes(estudante.getIes());
    RespostaFormularioPersonalizado resposta = resposta(41L);
    when(funcionarioRepository.findByToken(UUID.fromString(TOKEN))).thenReturn(Optional.of(funcionario));
    when(formularioService.buscarFuncionario(22L, TOKEN))
        .thenReturn(new com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.FormularioResponse(22L, "F", List.of()));
    when(respostaRepository.findByFormularioAndIes(any(), any(), any()))
        .thenReturn(new PageImpl<>(List.of(resposta)));
    when(itemRepository.findWithPerguntasByRespostaIds(List.of(41L))).thenReturn(List.of());
    when(vinculoRepository.countByFormularioId(22L)).thenReturn(1L);

    var result = service.respostasDoFormulario(22L, TOKEN, 0, 10);

    assertEquals(22L, result.formulario().id());
    assertEquals(1, result.respostas().getTotalElements());
    assertEquals(41L, result.respostas().getContent().getFirst().id());
  }

  private RespostaFormularioPersonalizado resposta(Long id) {
    RespostaFormularioPersonalizado resposta = new RespostaFormularioPersonalizado();
    resposta.setId(id);
    resposta.setUsuario(estudante);
    resposta.setFormulario(formulario);
    return resposta;
  }

  @Test
  void formularioEncerradoNaoAceitaEnviarEditarNemExcluir() {
    permitirAcessoEstudante();
    formulario.setEncerradoEm(LocalDateTime.of(2026, 12, 12, 10, 0));

    assertEquals(HttpStatus.CONFLICT, erroAoResponder().getStatusCode());
    ResponseStatusException edicao =
        assertThrows(
            ResponseStatusException.class,
            () -> service.atualizarMinhaResposta(22L, 41L, new RespostaRequest(List.of()), TOKEN));
    ResponseStatusException exclusao =
        assertThrows(ResponseStatusException.class, () -> service.excluirMinhaResposta(22L, 41L, TOKEN));
    assertEquals(HttpStatus.CONFLICT, edicao.getStatusCode());
    assertEquals(HttpStatus.CONFLICT, exclusao.getStatusCode());
    verify(respostaRepository, never()).save(any());
    verify(respostaRepository, never()).delete(any());
  }

  @Test
  void prazoVencidoNaoAceitaRespostaMasODiaDoPrazoAceita() {
    permitirAcessoEstudante();
    formulario.setPrazo(LocalDate.of(2026, 12, 12));
    assertEquals(HttpStatus.CONFLICT, erroAoResponder().getStatusCode());

    formulario.setPrazo(LocalDate.of(2026, 12, 13));
    assertTrue(formulario.aceitaRespostas(LocalDate.now(clock)));
  }

  private ResponseStatusException erroAoResponder() {
    return assertThrows(
        ResponseStatusException.class,
        () -> service.criar(22L, new RespostaRequest(List.of()), TOKEN));
  }

  private void permitirAcessoEstudante() {
    when(estudanteRepository.findByToken(UUID.fromString(TOKEN))).thenReturn(Optional.of(estudante));
    when(formularioRepository.findForAccess(22L, 9L)).thenReturn(Optional.of(formulario));
  }

  private PerguntaFormularioPersonalizado pergunta(Long id, String enunciado) {
    PerguntaFormularioPersonalizado pergunta = new PerguntaFormularioPersonalizado();
    pergunta.setId(id);
    pergunta.setEnunciado(enunciado);
    return pergunta;
  }
}
