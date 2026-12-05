package com.tccseed.tcc_seed.service.formulariopersonalizado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;

import com.tccseed.tcc_seed.controller.formulariopersonalizado.dto.PerguntaFormularioRequest;
import com.tccseed.tcc_seed.domain.entity.PerguntaFormularioPersonalizado;
import com.tccseed.tcc_seed.repository.FuncionarioRepository;
import com.tccseed.tcc_seed.repository.PerguntaFormularioPersonalizadoRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PerguntaFormularioPersonalizadoServiceTest {
  private static final String TOKEN = "10000000-0000-4000-8000-000000000006";
  @Mock PerguntaFormularioPersonalizadoRepository perguntaRepository;
  @Mock FuncionarioRepository funcionarioRepository;
  @Mock PerguntaStoreService perguntaStore;
  @InjectMocks PerguntaFormularioPersonalizadoService service;

  @Test
  void reutilizaEnunciadoExistenteIgnorandoEspacosECapitalizacao() {
    PerguntaFormularioPersonalizado existente = new PerguntaFormularioPersonalizado();
    existente.setId(44L);
    existente.setEnunciado("Pergunta existente");
    when(perguntaRepository.findByEnunciadoNormalizado("pergunta existente"))
        .thenReturn(Optional.of(existente));

    var resolvidas = service.resolvePerguntas(
        List.of(new PerguntaFormularioRequest("  PERGUNTA EXISTENTE  ")));

    assertEquals(44L, resolvidas.getFirst().getId());
    verify(perguntaStore, never()).criarSeAusente(anyString());
  }

  @Test
  void resolvePerguntaNovaUsandoStore() {
    PerguntaFormularioPersonalizado nova = pergunta(45L, "Nova pergunta");
    when(perguntaRepository.findByEnunciadoNormalizado("nova pergunta")).thenReturn(Optional.empty());
    when(perguntaStore.criarSeAusente("Nova pergunta")).thenReturn(Optional.of(nova));

    var result = service.resolvePerguntas(List.of(new PerguntaFormularioRequest(" Nova pergunta ")));

    assertEquals(45L, result.getFirst().getId());
    verify(perguntaStore).criarSeAusente("Nova pergunta");
  }

  @Test
  void storeConcorrenteFazConsultaNovamenteNoRepositorio() {
    PerguntaFormularioPersonalizado existente = pergunta(46L, "Concorrente");
    when(perguntaRepository.findByEnunciadoNormalizado("concorrente"))
        .thenReturn(Optional.empty(), Optional.of(existente));
    when(perguntaStore.criarSeAusente("Concorrente")).thenReturn(Optional.empty());

    var result = service.resolvePerguntas(List.of(new PerguntaFormularioRequest("Concorrente")));

    assertEquals(46L, result.getFirst().getId());
  }

  @Test
  void impossibilidadeDeResolverPerguntaFalhaExplicitamente() {
    when(perguntaRepository.findByEnunciadoNormalizado("sem registro"))
        .thenReturn(Optional.empty(), Optional.empty());
    when(perguntaStore.criarSeAusente("Sem registro")).thenReturn(Optional.empty());

    assertThrows(
        IllegalStateException.class,
        () -> service.resolvePerguntas(List.of(new PerguntaFormularioRequest("Sem registro"))));
  }

  @Test
  void perguntaNulaOuDuplicadaRetorna400() {
    ResponseStatusException nullRequest =
        assertThrows(ResponseStatusException.class, () -> service.resolvePerguntas(java.util.Arrays.asList((PerguntaFormularioRequest) null)));
    when(perguntaRepository.findByEnunciadoNormalizado("mesma")).thenReturn(Optional.of(pergunta(1L, "Mesma")));
    ResponseStatusException duplicate =
        assertThrows(
            ResponseStatusException.class,
            () -> service.resolvePerguntas(List.of(new PerguntaFormularioRequest("Mesma"), new PerguntaFormularioRequest(" mesma "))));

    assertEquals(HttpStatus.BAD_REQUEST, nullRequest.getStatusCode());
    assertEquals(HttpStatus.BAD_REQUEST, duplicate.getStatusCode());
  }

  @Test
  void listaPerguntasDoFuncionarioComFiltroNormalizado() {
    when(funcionarioRepository.findByToken(UUID.fromString(TOKEN)))
        .thenReturn(Optional.of(new com.tccseed.tcc_seed.domain.entity.Funcionario()));
    PerguntaFormularioPersonalizado pergunta = pergunta(10L, "Sono");
    when(perguntaRepository.buscar(any(), any(PageRequest.class)))
        .thenReturn(new PageImpl<>(List.of(pergunta)));

    var result = service.listar(0, 10, "  sono  ", TOKEN);

    assertEquals("Sono", result.getContent().getFirst().enunciado());
    verify(perguntaRepository).buscar("sono", PageRequest.of(0, 10));
  }

  @Test
  void listagemRejeitaTokenInvalidoFuncionarioAusenteEPaginacaoInvalida() {
    ResponseStatusException malformed =
        assertThrows(ResponseStatusException.class, () -> service.listar(0, 10, null, "invalido"));
    assertEquals(HttpStatus.NOT_FOUND, malformed.getStatusCode());

    when(funcionarioRepository.findByToken(UUID.fromString(TOKEN))).thenReturn(Optional.empty());
    ResponseStatusException missing =
        assertThrows(ResponseStatusException.class, () -> service.listar(0, 10, null, TOKEN));
    assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode());

    when(funcionarioRepository.findByToken(UUID.fromString(TOKEN)))
        .thenReturn(Optional.of(new com.tccseed.tcc_seed.domain.entity.Funcionario()));
    ResponseStatusException invalidPage =
        assertThrows(ResponseStatusException.class, () -> service.listar(-1, 10, null, TOKEN));
    assertEquals(HttpStatus.BAD_REQUEST, invalidPage.getStatusCode());
  }

  private PerguntaFormularioPersonalizado pergunta(Long id, String enunciado) {
    PerguntaFormularioPersonalizado pergunta = new PerguntaFormularioPersonalizado();
    pergunta.setId(id);
    pergunta.setEnunciado(enunciado);
    return pergunta;
  }
}
