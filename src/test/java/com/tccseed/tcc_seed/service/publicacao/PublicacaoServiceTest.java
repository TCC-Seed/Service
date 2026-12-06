package com.tccseed.tcc_seed.service.publicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tccseed.tcc_seed.controller.publicacao.dto.PublicacaoAtualizacaoRequest;
import com.tccseed.tcc_seed.controller.publicacao.dto.PublicacaoRequest;
import com.tccseed.tcc_seed.domain.entity.Funcionario;
import com.tccseed.tcc_seed.domain.entity.Ies;
import com.tccseed.tcc_seed.domain.entity.Publicacao;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.FuncionarioRepository;
import com.tccseed.tcc_seed.repository.PublicacaoRepository;
import com.tccseed.tcc_seed.service.auditoria.AuditoriaService;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PublicacaoServiceTest {
  private static final UUID TOKEN = UUID.randomUUID();

  @Mock private PublicacaoRepository publicacaoRepository;
  @Mock private FuncionarioRepository funcionarioRepository;
  @Mock private EstudanteRepository estudanteRepository;
  @Mock private AuditoriaService auditoriaService;
  private PublicacaoService service;
  private final Long id = 1L;
  private final PublicacaoRequest request =
      new PublicacaoRequest("Título", "Descrição", LocalDate.now(), List.of("Evento"));
  private final PublicacaoAtualizacaoRequest atualizacaoRequest =
      new PublicacaoAtualizacaoRequest("Título", "Descrição", LocalDate.now(), List.of("Evento"));

  @BeforeEach
  void preparar() {
    service =
        new PublicacaoService(
            publicacaoRepository, funcionarioRepository, estudanteRepository, auditoriaService);
  }

  @Test
  void criarRejeitaRoleDeEstudante() {
    ResponseStatusException erro =
        assertThrows(
            ResponseStatusException.class,
            () -> service.criar(request, TOKEN, "ROLE_ESTUDANTE"));

    assertEquals(HttpStatus.FORBIDDEN, erro.getStatusCode());
    verify(funcionarioRepository, never()).findByToken(TOKEN);
    verify(publicacaoRepository, never()).save(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void listarFiltraPelaIesEPorCategoria() {
    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(7L));
    when(publicacaoRepository.findVisiveisPorIesECategoria(7L, "Evento"))
        .thenReturn(List.of());

    assertEquals(List.of(), service.listar(TOKEN, "Evento"));

    verify(publicacaoRepository).findVisiveisPorIesECategoria(7L, "Evento");
  }

  @Test
  void estudanteNaoPodeEditarPublicacao() {
    when(funcionarioRepository.findByToken(TOKEN)).thenReturn(Optional.empty());

    ResponseStatusException erro =
            assertThrows(
                ResponseStatusException.class,
                () -> service.atualizar(id, atualizacaoRequest, TOKEN));

    assertEquals(HttpStatus.FORBIDDEN, erro.getStatusCode());
    verify(publicacaoRepository, never()).findComFuncionarioECategoriasPorId(id);
  }

  @Test
  void funcionarioCriaPublicacaoComCategoriasNormalizadas() {
    Funcionario funcionario = funcionario(7L);
    when(funcionarioRepository.findByToken(TOKEN)).thenReturn(Optional.of(funcionario));
    when(publicacaoRepository.save(any(Publicacao.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    PublicacaoRequest request =
        new PublicacaoRequest("Título", "Descrição", LocalDate.now(), List.of(" Evento ", "Evento"));

    var response = service.criar(request, TOKEN, "ROLE_FUNCIONARIO");

    assertEquals(List.of("Evento"), response.categorias());
    verify(publicacaoRepository).save(any(Publicacao.class));
    InOrder ordem = inOrder(auditoriaService, publicacaoRepository);
    ordem.verify(auditoriaService).identificarUsuario(funcionario);
    ordem.verify(publicacaoRepository).save(any(Publicacao.class));
  }

  @Test
  void funcionarioAusenteNaoPodeCriarPublicacao() {
    when(funcionarioRepository.findByToken(TOKEN)).thenReturn(Optional.empty());

    ResponseStatusException exception =
        assertThrows(ResponseStatusException.class, () -> service.criar(request, TOKEN, "ROLE_FUNCIONARIO"));

    assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
  }

  @Test
  void categoriasNulasOuVaziasSaoRejeitadas() {
    Funcionario funcionario = funcionario(7L);
    when(funcionarioRepository.findByToken(TOKEN)).thenReturn(Optional.of(funcionario));

    ResponseStatusException nullList =
        assertThrows(
            ResponseStatusException.class,
            () -> service.criar(new PublicacaoRequest("T", "D", LocalDate.now(), null), TOKEN, "ROLE_FUNCIONARIO"));
    ResponseStatusException blankCategory =
        assertThrows(
            ResponseStatusException.class,
            () -> service.criar(new PublicacaoRequest("T", "D", LocalDate.now(), List.of(" ")), TOKEN, "ROLE_FUNCIONARIO"));

    assertEquals(HttpStatus.BAD_REQUEST, nullList.getStatusCode());
    assertEquals(HttpStatus.BAD_REQUEST, blankCategory.getStatusCode());
  }

  @Test
  void listarUsaIesDoEstudanteERejeitaUsuarioSemIes() {
    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.empty());
    when(estudanteRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(9L));
    when(publicacaoRepository.findVisiveisPorIesECategoria(9L, null)).thenReturn(List.of());

    assertTrue(service.listar(TOKEN, null).isEmpty());

    when(estudanteRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.empty());
    ResponseStatusException exception =
        assertThrows(ResponseStatusException.class, () -> service.listar(TOKEN, null));
    assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
  }

  @Test
  void buscaPublicacaoVisivelOuRetorna404() {
    Publicacao publicacao = publicacao(funcionario(7L));
    when(funcionarioRepository.findIesIdByToken(TOKEN)).thenReturn(Optional.of(7L));
    when(publicacaoRepository.findVisivelPorIdEIes(id, 7L)).thenReturn(Optional.of(publicacao));

    assertEquals("Título", service.buscarPorId(id, TOKEN).titulo());

    when(publicacaoRepository.findVisivelPorIdEIes(id, 7L)).thenReturn(Optional.empty());
    ResponseStatusException exception =
        assertThrows(ResponseStatusException.class, () -> service.buscarPorId(id, TOKEN));
    assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
  }

  @Test
  void atualizaPublicacaoDaMesmaIes() {
    Funcionario funcionario = funcionario(7L);
    Publicacao publicacao = publicacao(funcionario);
    when(funcionarioRepository.findByToken(TOKEN)).thenReturn(Optional.of(funcionario));
    when(publicacaoRepository.findComFuncionarioECategoriasPorId(id)).thenReturn(Optional.of(publicacao));
    when(publicacaoRepository.save(any(Publicacao.class))).thenAnswer(invocation -> invocation.getArgument(0));

    var response = service.atualizar(id, atualizacaoRequest, TOKEN);

    assertEquals("Título", response.titulo());
    verify(publicacaoRepository).save(publicacao);
    InOrder ordem = inOrder(auditoriaService, publicacaoRepository);
    ordem.verify(auditoriaService).identificarUsuario(funcionario);
    ordem.verify(publicacaoRepository).save(publicacao);
  }

  @Test
  void editarPublicacaoInexistenteOuDeOutraIesRetorna404Ou403() {
    when(funcionarioRepository.findByToken(TOKEN)).thenReturn(Optional.of(funcionario(8L)));
    when(publicacaoRepository.findComFuncionarioECategoriasPorId(id)).thenReturn(Optional.empty());
    ResponseStatusException missing =
        assertThrows(ResponseStatusException.class, () -> service.atualizar(id, atualizacaoRequest, TOKEN));
    assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode());

    when(publicacaoRepository.findComFuncionarioECategoriasPorId(id))
        .thenReturn(Optional.of(publicacao(funcionario(7L))));
    ResponseStatusException forbidden =
        assertThrows(ResponseStatusException.class, () -> service.atualizar(id, atualizacaoRequest, TOKEN));
    assertEquals(HttpStatus.FORBIDDEN, forbidden.getStatusCode());
  }

  @Test
  void excluiPublicacaoDaMesmaIesERejeitaOutraIes() {
    Funcionario funcionario = funcionario(7L);
    Publicacao publicacao = publicacao(funcionario);
    when(funcionarioRepository.findByToken(TOKEN)).thenReturn(Optional.of(funcionario));
    when(publicacaoRepository.findComFuncionarioECategoriasPorId(id)).thenReturn(Optional.of(publicacao));

    service.excluir(id, TOKEN);
    verify(publicacaoRepository).delete(publicacao);
    InOrder ordem = inOrder(auditoriaService, publicacaoRepository);
    ordem.verify(auditoriaService).identificarUsuario(funcionario);
    ordem.verify(publicacaoRepository).delete(publicacao);

    when(funcionarioRepository.findByToken(TOKEN)).thenReturn(Optional.of(funcionario(8L)));
    ResponseStatusException exception =
        assertThrows(ResponseStatusException.class, () -> service.excluir(id, TOKEN));
    assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
  }

  private Funcionario funcionario(Long iesId) {
    Ies ies = new Ies();
    ies.setId(iesId);
    Funcionario funcionario = new Funcionario();
    funcionario.setIes(ies);
    return funcionario;
  }

  private Publicacao publicacao(Funcionario funcionario) {
    Publicacao publicacao = new Publicacao();
    publicacao.setId(id);
    publicacao.setTitulo("Título");
    publicacao.setDescricao("Descrição");
    publicacao.setDataPublicacao(LocalDate.now());
    publicacao.setCategorias(Set.of("Evento"));
    publicacao.setFuncionario(funcionario);
    return publicacao;
  }
}
