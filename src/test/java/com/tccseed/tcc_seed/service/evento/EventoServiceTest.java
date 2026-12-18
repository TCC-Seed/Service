package com.tccseed.tcc_seed.service.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tccseed.tcc_seed.controller.evento.dto.EventoAtualizacaoRequest;
import com.tccseed.tcc_seed.controller.evento.dto.EventoCriacaoRequest;
import com.tccseed.tcc_seed.domain.entity.Evento;
import com.tccseed.tcc_seed.domain.entity.Funcionario;
import com.tccseed.tcc_seed.domain.entity.Ies;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.EventoRepository;
import com.tccseed.tcc_seed.repository.FuncionarioRepository;
import com.tccseed.tcc_seed.repository.IesRepository;
import com.tccseed.tcc_seed.service.auditoria.AuditoriaService;
import com.tccseed.tcc_seed.service.notificacao.EventoCriado;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class EventoServiceTest {
  private static final UUID TOKEN = UUID.randomUUID();

  @Mock private EventoRepository eventoRepository;
  @Mock private FuncionarioRepository funcionarioRepository;
  @Mock private EstudanteRepository estudanteRepository;
  @Mock private IesRepository iesRepository;
  @Mock private AuditoriaService auditoriaService;
  @Mock private ApplicationEventPublisher publicador;
  private EventoService service;

  @BeforeEach
  void preparar() {
    service =
        new EventoService(
            eventoRepository,
            funcionarioRepository,
            estudanteRepository,
            iesRepository,
            auditoriaService,
            publicador);
  }

  @Test
  void estudanteNaoPodeCriarEvento() {
    EventoCriacaoRequest request =
        new EventoCriacaoRequest("Feira", LocalDate.now(), null, null, null, "Descrição", List.of());

    ResponseStatusException erro =
        assertThrows(
            ResponseStatusException.class,
            () -> service.criar(request, TOKEN, "ROLE_ESTUDANTE"));

    assertEquals(HttpStatus.FORBIDDEN, erro.getStatusCode());
    verify(funcionarioRepository, never()).findIesIdByToken(TOKEN);
    verify(eventoRepository, never()).save(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void listarFiltraPelaIesDoUsuario() {
    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(7L));
    when(eventoRepository.findVisiveisPorIesECategoria(7L, "Tecnologia"))
        .thenReturn(List.of());

    assertEquals(List.of(), service.listar(TOKEN, "Tecnologia"));

    verify(eventoRepository).findVisiveisPorIesECategoria(7L, "Tecnologia");
  }

  @Test
  void funcionarioDeOutraIesNaoPodeEditarEvento() {
    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(8L));
    Evento evento = new Evento();
    evento.setIes(java.util.Set.of(ies(7L)));
    when(eventoRepository.findComCategoriasEInstituicoesPorId(1L))
        .thenReturn(Optional.of(evento));
    EventoAtualizacaoRequest request =
        new EventoAtualizacaoRequest("Feira", LocalDate.now(), null, null, null, "Descrição", List.of(), List.of(8L));

    ResponseStatusException erro =
        assertThrows(
            ResponseStatusException.class,
            () -> service.atualizar(1L, request, TOKEN, "ROLE_FUNCIONARIO"));

    assertEquals(HttpStatus.FORBIDDEN, erro.getStatusCode());
    verify(eventoRepository, never()).save(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void funcionarioCriaEventoNaPropriaIes() {
    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(7L));
    Funcionario funcionario = funcionario(7L);
    when(funcionarioRepository.findByToken(TOKEN)).thenReturn(Optional.of(funcionario));
    when(iesRepository.findById(7L)).thenReturn(Optional.of(ies(7L)));
    when(eventoRepository.save(any(Evento.class))).thenAnswer(invocation -> invocation.getArgument(0));
    EventoCriacaoRequest request =
        new EventoCriacaoRequest("Feira", LocalDate.now(), null, null, "https://exemplo", "Descrição", List.of(" Feira ", "Feira"));

    var response = service.criar(request, TOKEN, "ROLE_FUNCIONARIO");

    assertEquals(List.of("Feira"), response.categorias());
    assertEquals(List.of(7L), response.iesIds());
    InOrder ordem = inOrder(auditoriaService, eventoRepository, publicador);
    ordem.verify(auditoriaService).identificarUsuario(funcionario);
    ordem.verify(eventoRepository).save(any(Evento.class));
    ArgumentCaptor<EventoCriado> aviso = ArgumentCaptor.forClass(EventoCriado.class);
    ordem.verify(publicador).publishEvent(aviso.capture());
    assertEquals(List.of(7L), aviso.getValue().iesIds());
    assertEquals(funcionario.getId(), aviso.getValue().autorId());
    assertEquals("Feira", aviso.getValue().titulo());
    assertEquals("https://exemplo", aviso.getValue().link());
  }

  @Test
  void criacaoGuardaTituloSemEspacosEHorarioDeInicio() {
    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(7L));
    when(funcionarioRepository.findByToken(TOKEN)).thenReturn(Optional.of(funcionario(7L)));
    when(iesRepository.findById(7L)).thenReturn(Optional.of(ies(7L)));
    when(eventoRepository.save(any(Evento.class))).thenAnswer(invocation -> invocation.getArgument(0));
    EventoCriacaoRequest request =
        new EventoCriacaoRequest(
            "  Roda de conversa  ",
            LocalDate.now(),
            LocalTime.of(19, 30),
            null,
            null,
            "Descrição",
            List.of("Sono e descanso"));

    var response = service.criar(request, TOKEN, "ROLE_FUNCIONARIO");

    assertEquals("Roda de conversa", response.titulo());
    assertEquals(LocalTime.of(19, 30), response.horaInicio());
  }

  @Test
  void atualizacaoTrocaTituloERemoveHorario() {
    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(7L));
    when(funcionarioRepository.findByToken(TOKEN)).thenReturn(Optional.of(funcionario(7L)));
    Evento evento = evento(Set.of(ies(7L)));
    evento.setHoraInicio(LocalTime.of(8, 0));
    when(eventoRepository.findComCategoriasEInstituicoesPorId(1L)).thenReturn(Optional.of(evento));
    when(iesRepository.findAllById(Set.of(7L))).thenReturn(List.of(ies(7L)));
    when(eventoRepository.save(any(Evento.class))).thenAnswer(invocation -> invocation.getArgument(0));
    EventoAtualizacaoRequest request =
        new EventoAtualizacaoRequest(
            "Oficina", LocalDate.now(), null, null, null, "D", List.of("Sono"), List.of(7L));

    var response = service.atualizar(1L, request, TOKEN, "ROLE_FUNCIONARIO");

    assertEquals("Oficina", response.titulo());
    assertEquals(null, response.horaInicio());
  }

  @Test
  void criacaoRejeitaFuncionarioSemIesOuIesInexistente() {
    EventoCriacaoRequest request =
        new EventoCriacaoRequest("Feira", LocalDate.now(), null, null, null, "Descrição", List.of("Feira"));
    ResponseStatusException noEmployee =
        assertThrows(ResponseStatusException.class, () -> service.criar(request, TOKEN, "ROLE_ESTUDANTE"));
    assertEquals(HttpStatus.FORBIDDEN, noEmployee.getStatusCode());

    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(7L));
    when(iesRepository.findById(7L)).thenReturn(Optional.empty());
    ResponseStatusException noIes =
        assertThrows(ResponseStatusException.class, () -> service.criar(request, TOKEN, "ROLE_FUNCIONARIO"));
    assertEquals(HttpStatus.FORBIDDEN, noIes.getStatusCode());
  }

  @Test
  void criacaoRejeitaListaDeCategoriasInvalida() {
    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(7L));
    when(funcionarioRepository.findByToken(TOKEN)).thenReturn(Optional.of(funcionario(7L)));
    when(iesRepository.findById(7L)).thenReturn(Optional.of(ies(7L)));

    ResponseStatusException missing =
        assertThrows(
            ResponseStatusException.class,
            () -> service.criar(new EventoCriacaoRequest("Feira", LocalDate.now(), null, null, null, "D", null), TOKEN, "ROLE_FUNCIONARIO"));
    ResponseStatusException blank =
        assertThrows(
            ResponseStatusException.class,
            () -> service.criar(new EventoCriacaoRequest("Feira", LocalDate.now(), null, null, null, "D", List.of(" ")), TOKEN, "ROLE_FUNCIONARIO"));

    assertEquals(HttpStatus.BAD_REQUEST, missing.getStatusCode());
    assertEquals(HttpStatus.BAD_REQUEST, blank.getStatusCode());
  }

  @Test
  void listarUsaIesDoEstudanteOuRejeitaUsuarioDesconhecido() {
    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.empty());
    when(estudanteRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(7L));
    when(eventoRepository.findVisiveisPorIesECategoria(7L, null)).thenReturn(List.of());

    assertTrue(service.listar(TOKEN, null).isEmpty());

    when(estudanteRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.empty());
    ResponseStatusException exception =
        assertThrows(ResponseStatusException.class, () -> service.listar(TOKEN, null));
    assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
  }

  @Test
  void buscarEventoVisivelOuRetorna404() {
    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(7L));
    Evento evento = evento(Set.of(ies(7L)));
    when(eventoRepository.findVisivelPorIdEIes(1L, 7L)).thenReturn(Optional.of(evento));

    assertEquals(List.of(7L), service.buscarPorId(1L, TOKEN).iesIds());

    when(eventoRepository.findVisivelPorIdEIes(1L, 7L)).thenReturn(Optional.empty());
    ResponseStatusException exception =
        assertThrows(ResponseStatusException.class, () -> service.buscarPorId(1L, TOKEN));
    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void atualizarValidaVinculosIesECategorias() {
    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(7L));
    Funcionario funcionario = funcionario(7L);
    when(funcionarioRepository.findByToken(TOKEN)).thenReturn(Optional.of(funcionario));
    Evento evento = evento(Set.of(ies(7L)));
    when(eventoRepository.findComCategoriasEInstituicoesPorId(1L)).thenReturn(Optional.of(evento));
    when(iesRepository.findAllById(Set.of(7L))).thenReturn(List.of(ies(7L)));
    when(eventoRepository.save(any(Evento.class))).thenAnswer(invocation -> invocation.getArgument(0));
    EventoAtualizacaoRequest valid =
        new EventoAtualizacaoRequest("Feira", LocalDate.now(), null, null, null, "Atualizado", List.of("  Feira  "), List.of(7L));

    assertEquals(List.of("Feira"), service.atualizar(1L, valid, TOKEN, "ROLE_FUNCIONARIO").categorias());
    InOrder ordem = inOrder(auditoriaService, eventoRepository);
    ordem.verify(auditoriaService).identificarUsuario(funcionario);
    ordem.verify(eventoRepository).save(any(Evento.class));

    ResponseStatusException emptyIes =
        assertThrows(
            ResponseStatusException.class,
            () -> service.atualizar(1L, new EventoAtualizacaoRequest("Feira", LocalDate.now(), null, null, null, "D", List.of("X"), List.of()), TOKEN, "ROLE_FUNCIONARIO"));
    ResponseStatusException missingOwnIes =
        assertThrows(
            ResponseStatusException.class,
            () -> service.atualizar(1L, new EventoAtualizacaoRequest("Feira", LocalDate.now(), null, null, null, "D", List.of("X"), List.of(8L)), TOKEN, "ROLE_FUNCIONARIO"));
    assertEquals(HttpStatus.BAD_REQUEST, emptyIes.getStatusCode());
    assertEquals(HttpStatus.FORBIDDEN, missingOwnIes.getStatusCode());
  }

  @Test
  void atualizarRejeitaIdsNulosOuIesInexistente() {
    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(7L));
    when(eventoRepository.findComCategoriasEInstituicoesPorId(1L)).thenReturn(Optional.of(evento(Set.of(ies(7L)))));
    EventoAtualizacaoRequest nullId =
        new EventoAtualizacaoRequest("Feira", LocalDate.now(), null, null, null, "D", List.of("X"), java.util.Arrays.asList((Long) null));
    ResponseStatusException nullIes =
        assertThrows(ResponseStatusException.class, () -> service.atualizar(1L, nullId, TOKEN, "ROLE_FUNCIONARIO"));
    assertEquals(HttpStatus.BAD_REQUEST, nullIes.getStatusCode());

    when(iesRepository.findAllById(Set.of(7L))).thenReturn(List.of());
    EventoAtualizacaoRequest nonexistent =
        new EventoAtualizacaoRequest("Feira", LocalDate.now(), null, null, null, "D", List.of("X"), List.of(7L));
    ResponseStatusException missingIes =
        assertThrows(ResponseStatusException.class, () -> service.atualizar(1L, nonexistent, TOKEN, "ROLE_FUNCIONARIO"));
    assertEquals(HttpStatus.BAD_REQUEST, missingIes.getStatusCode());
  }

  @Test
  void excluirEventoDaIesAssociada() {
    Evento evento = evento(Set.of(ies(7L)));
    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(7L));
    Funcionario funcionario = funcionario(7L);
    when(funcionarioRepository.findByToken(TOKEN)).thenReturn(Optional.of(funcionario));
    when(eventoRepository.findComCategoriasEInstituicoesPorId(1L)).thenReturn(Optional.of(evento));

    service.excluir(1L, TOKEN, "ROLE_FUNCIONARIO");

    verify(eventoRepository).delete(evento);
    InOrder ordem = inOrder(auditoriaService, eventoRepository);
    ordem.verify(auditoriaService).identificarUsuario(funcionario);
    ordem.verify(eventoRepository).delete(evento);
  }

  private Evento evento(Set<Ies> instituicoes) {
    Evento evento = new Evento();
    evento.setId(1L);
    evento.setTitulo("Feira");
    evento.setDataInicio(LocalDate.now());
    evento.setDescricao("Evento");
    evento.setCategorias(Set.of("Feira"));
    evento.setIes(instituicoes);
    return evento;
  }

  private Ies ies(Long id) {
    Ies ies = new Ies();
    ies.setId(id);
    return ies;
  }

  private Funcionario funcionario(Long iesId) {
    Funcionario funcionario = new Funcionario();
    funcionario.setIes(ies(iesId));
    return funcionario;
  }
}
