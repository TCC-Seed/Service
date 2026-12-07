package com.tccseed.tcc_seed.service.formulariobase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tccseed.tcc_seed.controller.formulariobase.dto.FormularioBaseRequest;
import com.tccseed.tcc_seed.domain.entity.Estudante;
import com.tccseed.tcc_seed.domain.entity.FormularioBase;
import com.tccseed.tcc_seed.exception.CampoInvalidoException;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.FormularioBaseRepository;
import com.tccseed.tcc_seed.service.auditoria.AuditoriaService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class FormularioBaseEstudanteServiceTest {
  private static final UUID TOKEN = UUID.fromString("10000000-0000-4000-8000-000000000001");
  private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");
  private static final LocalDate HOJE = LocalDate.of(2026, 12, 7);

  @Mock private EstudanteRepository estudanteRepository;
  @Mock private FormularioBaseRepository formularioRepository;
  @Mock private FormularioBaseConsultaService consultaService;
  @Mock private AuditoriaService auditoriaService;
  private final FormularioBaseResponseMapper mapper = new FormularioBaseResponseMapper();
  private FormularioBaseEstudanteService service;

  @BeforeEach
  void setUp() {
    service = serviceNoInstante("2026-12-07T15:00:00Z");
  }

  private FormularioBaseEstudanteService serviceNoInstante(String instante) {
    return new FormularioBaseEstudanteService(
        estudanteRepository,
        formularioRepository,
        consultaService,
        mapper,
        auditoriaService,
        Clock.fixed(Instant.parse(instante), BRASILIA));
  }

  @Test
  void listaBuscaOIdDoDonoPeloUuidDaSessao() {
    when(estudanteRepository.findIdByToken(TOKEN)).thenReturn(Optional.of(42L));

    service.listar(TOKEN, null, null, "desc", 0, 20, "secaoSono");

    verify(consultaService).listarEstudante(42L, null, null, "desc", 0, 20, "secaoSono");
  }

  @Test
  void respostaDeOutroEstudanteRetorna404() {
    Estudante estudante = new Estudante();
    estudante.setId(42L);
    when(estudanteRepository.findByToken(TOKEN)).thenReturn(Optional.of(estudante));
    when(formularioRepository.findOwnedById(99L, 42L)).thenReturn(Optional.empty());

    ResponseStatusException exception =
        assertThrows(ResponseStatusException.class, () -> service.buscar(TOKEN, 99L));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    verify(formularioRepository).findOwnedById(99L, 42L);
  }

  @Test
  void criarSemDataUsaHojeEmBrasilia() {
    Estudante estudante = new Estudante();
    estudante.setId(42L);
    when(estudanteRepository.findByToken(TOKEN)).thenReturn(Optional.of(estudante));
    when(formularioRepository.save(any(FormularioBase.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    service.criar(TOKEN, request());

    ArgumentCaptor<FormularioBase> captor = ArgumentCaptor.forClass(FormularioBase.class);
    verify(formularioRepository).save(captor.capture());
    assertEquals(42L, captor.getValue().getEstudante().getId());
    assertEquals(HOJE, captor.getValue().getDataPreenchimento());
    assertEquals("nota", captor.getValue().getAnotacao());
    assertEquals(3, captor.getValue().getSecaoAcess());
    assertEquals(4, captor.getValue().getSecaoBemEstar());
    InOrder ordem = inOrder(auditoriaService, formularioRepository);
    ordem.verify(auditoriaService).identificarUsuario(estudante);
    ordem.verify(formularioRepository).save(any(FormularioBase.class));
  }

  @Test
  void estudanteInexistenteRetorna404SemConsultarResposta() {
    when(estudanteRepository.findByToken(TOKEN)).thenReturn(Optional.empty());

    ResponseStatusException exception =
        assertThrows(ResponseStatusException.class, () -> service.buscar(TOKEN, 99L));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    verify(formularioRepository, never()).findOwnedById(any(), any());
  }

  @Test
  void listarEstudanteInexistenteRetorna404() {
    when(estudanteRepository.findIdByToken(TOKEN)).thenReturn(Optional.empty());

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () -> service.listar(TOKEN, null, null, "desc", 0, 20, null));

    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    verify(consultaService, never()).listarEstudante(any(), any(), any(), any(), anyInt(), anyInt(), any());
  }

  @Test
  void buscarFormularioProprioMapeiaDetalhe() {
    Estudante estudante = new Estudante();
    estudante.setId(42L);
    FormularioBase formulario = new FormularioBase();
    formulario.setId(99L);
    formulario.setDataPreenchimento(LocalDate.of(2026, 1, 2));
    formulario.setAnotacao("anotação própria");
    when(estudanteRepository.findByToken(TOKEN)).thenReturn(Optional.of(estudante));
    when(formularioRepository.findOwnedById(99L, 42L)).thenReturn(Optional.of(formulario));

    var response = service.buscar(TOKEN, 99L);

    assertEquals(99L, response.getId());
    assertEquals("anotação própria", response.getAnotacao());
  }

  @Test
  void atualizarFormularioProprioPersisteAlteracoes() {
    Estudante estudante = new Estudante();
    estudante.setId(42L);
    FormularioBase formulario = new FormularioBase();
    formulario.setId(99L);
    when(estudanteRepository.findByToken(TOKEN)).thenReturn(Optional.of(estudante));
    when(formularioRepository.findOwnedById(99L, 42L)).thenReturn(Optional.of(formulario));
    when(formularioRepository.save(any(FormularioBase.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    var response = service.atualizar(TOKEN, 99L, request());

    assertEquals(99L, response.getId());
    assertEquals(3, formulario.getSecaoAcess());
    assertEquals(4, formulario.getSecaoBemEstar());
    assertEquals("nota", formulario.getAnotacao());
    verify(formularioRepository).save(formulario);
    InOrder ordem = inOrder(auditoriaService, formularioRepository);
    ordem.verify(auditoriaService).identificarUsuario(estudante);
    ordem.verify(formularioRepository).save(formulario);
  }

  @Test
  void excluirFormularioProprioEIdempotentementeBloqueiaNaoDono() {
    Estudante estudante = new Estudante();
    estudante.setId(42L);
    FormularioBase formulario = new FormularioBase();
    formulario.setId(99L);
    when(estudanteRepository.findByToken(TOKEN)).thenReturn(Optional.of(estudante));
    when(formularioRepository.findOwnedById(99L, 42L)).thenReturn(Optional.of(formulario));

    service.excluir(TOKEN, 99L);

    verify(formularioRepository).delete(formulario);
    InOrder ordem = inOrder(auditoriaService, formularioRepository);
    ordem.verify(auditoriaService).identificarUsuario(estudante);
    ordem.verify(formularioRepository).delete(formulario);
    when(formularioRepository.findOwnedById(99L, 42L)).thenReturn(Optional.empty());
    ResponseStatusException exception =
        assertThrows(ResponseStatusException.class, () -> service.excluir(TOKEN, 99L));
    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void criarAceitaADataDeHoje() {
    assertEquals(HOJE, dataSalvaAoCriar(service, request(HOJE)));
  }

  @Test
  void criarAceitaADataDeOntem() {
    assertEquals(HOJE.minusDays(1), dataSalvaAoCriar(service, request(HOJE.minusDays(1))));
  }

  @Test
  void criarRecusaADataDeAmanhaSemSalvar() {
    assertDataRecusada(HOJE.plusDays(1));
  }

  @Test
  void criarRecusaADataDeAnteontemSemSalvar() {
    assertDataRecusada(HOJE.minusDays(2));
  }

  @Test
  void criarSemDataAs23h30EmBrasiliaUsaODiaDeBrasiliaENaoODoUtc() {
    FormularioBaseEstudanteService servicoANoite = serviceNoInstante("2026-12-08T02:30:00Z");

    assertEquals(HOJE, dataSalvaAoCriar(servicoANoite, request()));
  }

  @Test
  void criarAs23h30EmBrasiliaAceitaOntemDeBrasilia() {
    FormularioBaseEstudanteService servicoANoite = serviceNoInstante("2026-12-08T02:30:00Z");

    assertEquals(
        HOJE.minusDays(1), dataSalvaAoCriar(servicoANoite, request(HOJE.minusDays(1))));
  }

  @Test
  void atualizarNaoMudaADataDoRegistro() {
    Estudante estudante = new Estudante();
    estudante.setId(42L);
    FormularioBase formulario = new FormularioBase();
    formulario.setId(99L);
    formulario.setDataPreenchimento(HOJE.minusDays(1));
    when(estudanteRepository.findByToken(TOKEN)).thenReturn(Optional.of(estudante));
    when(formularioRepository.findOwnedById(99L, 42L)).thenReturn(Optional.of(formulario));
    when(formularioRepository.save(any(FormularioBase.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    service.atualizar(TOKEN, 99L, request(HOJE));

    assertEquals(HOJE.minusDays(1), formulario.getDataPreenchimento());
  }

  private LocalDate dataSalvaAoCriar(
      FormularioBaseEstudanteService servico, FormularioBaseRequest request) {
    Estudante estudante = new Estudante();
    estudante.setId(42L);
    when(estudanteRepository.findByToken(TOKEN)).thenReturn(Optional.of(estudante));
    when(formularioRepository.save(any(FormularioBase.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    servico.criar(TOKEN, request);

    ArgumentCaptor<FormularioBase> captor = ArgumentCaptor.forClass(FormularioBase.class);
    verify(formularioRepository).save(captor.capture());
    return captor.getValue().getDataPreenchimento();
  }

  private void assertDataRecusada(LocalDate data) {
    CampoInvalidoException exception =
        assertThrows(CampoInvalidoException.class, () -> service.criar(TOKEN, request(data)));

    assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    assertEquals("dataPreenchimento", exception.getCampo());
    verify(formularioRepository, never()).save(any(FormularioBase.class));
  }

  private FormularioBaseRequest request() {
    return request(null);
  }

  private FormularioBaseRequest request(LocalDate dataPreenchimento) {
    return new FormularioBaseRequest(
        4, 3, 2, 5, 1, 4, 3, 2, 5, 1, 4, 3, 2, 3, 4, "nota", dataPreenchimento);
  }
}
