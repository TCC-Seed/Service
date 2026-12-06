package com.tccseed.tcc_seed.service.formulariobase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.FormularioBaseRepository;
import com.tccseed.tcc_seed.service.auditoria.AuditoriaService;
import java.time.LocalDate;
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

  @Mock private EstudanteRepository estudanteRepository;
  @Mock private FormularioBaseRepository formularioRepository;
  @Mock private FormularioBaseConsultaService consultaService;
  @Mock private AuditoriaService auditoriaService;
  private final FormularioBaseResponseMapper mapper = new FormularioBaseResponseMapper();
  private FormularioBaseEstudanteService service;

  @BeforeEach
  void setUp() {
    service =
        new FormularioBaseEstudanteService(
            estudanteRepository, formularioRepository, consultaService, mapper, auditoriaService);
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
  void criarAssociaEstudanteDaSessaoEDataDoServidor() {
    Estudante estudante = new Estudante();
    estudante.setId(42L);
    when(estudanteRepository.findByToken(TOKEN)).thenReturn(Optional.of(estudante));
    when(formularioRepository.save(any(FormularioBase.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    service.criar(TOKEN, request());

    ArgumentCaptor<FormularioBase> captor = ArgumentCaptor.forClass(FormularioBase.class);
    verify(formularioRepository).save(captor.capture());
    assertEquals(42L, captor.getValue().getEstudante().getId());
    assertEquals(LocalDate.now(), captor.getValue().getDataPreenchimento());
    assertEquals("nota", captor.getValue().getAnotacao());
    assertTrue(captor.getValue().isSecaoAcess());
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
    assertTrue(formulario.isSecaoAcess());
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

  private FormularioBaseRequest request() {
    return new FormularioBaseRequest(
        true, true, false, true, false, true, false, true, false, true, false, true, false, true, "nota");
  }
}
