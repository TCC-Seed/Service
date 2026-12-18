package com.tccseed.tcc_seed.service.estudante;

import com.tccseed.tcc_seed.controller.estudante.dto.*;
import com.tccseed.tcc_seed.domain.entity.*;
import com.tccseed.tcc_seed.domain.enums.TipoUsuario;
import com.tccseed.tcc_seed.repository.*;
import com.tccseed.tcc_seed.exception.CampoInvalidoException;
import com.tccseed.tcc_seed.service.auditoria.AuditoriaService;
import com.tccseed.tcc_seed.service.auth.SenhaAlterada;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EstudanteServiceTest {
    @Mock UsuarioRepository usuarios;
    @Mock EstudanteRepository estudantes;
    @Mock AuditoriaService auditoria;
    @Mock PasswordEncoder encoder;
    @Mock ApplicationEventPublisher eventos;
    @Mock Clock clock;
    @InjectMocks EstudanteService service;
    Estudante estudante;
    UUID token;

    @BeforeEach
    void preparar() {
        lenient().when(clock.instant()).thenReturn(Instant.parse("2026-12-08T18:30:00Z"));
        lenient().when(clock.getZone()).thenReturn(ZoneId.of("America/Sao_Paulo"));
        token = UUID.randomUUID();
        estudante = new Estudante();
        estudante.setId(10L);
        estudante.setTipo(TipoUsuario.ESTUDANTE);
        estudante.setToken(token);
        estudante.setUsername("ana");
        estudante.setEmail("ana@example.com");
        estudante.setSenha("hash-antigo");
        estudante.setNome("Ana");
        estudante.setMatricula("123");
        estudante.setNascimento(LocalDate.of(2000, 1, 1));
        estudante.setPaisOrigem("Brasil");
        Ies ies = new Ies();
        ies.setId(5L);
        estudante.setIes(ies);
    }

    @Test
    void consultaUsaExclusivamenteTokenDoPrincipal() {
        when(usuarios.findByToken(token)).thenReturn(Optional.of(estudante));
        var response = service.consultar(token.toString());
        assertEquals(10L, response.id());
        assertEquals(5L, response.iesId());
        verify(usuarios).findByToken(token);
        verifyNoInteractions(estudantes, auditoria, encoder);
    }

    @Test
    void funcionarioNaoPodeConsultarEditarTrocarSenhaOuExcluir() {
        Funcionario funcionario = new Funcionario();
        funcionario.setTipo(TipoUsuario.FUNCIONARIO);
        when(usuarios.findByToken(token)).thenReturn(Optional.of(funcionario));
        status(HttpStatus.FORBIDDEN, () -> service.consultar(token.toString()));
        status(HttpStatus.FORBIDDEN, () -> service.atualizar(token.toString(), patch()));
        status(HttpStatus.FORBIDDEN, () -> service.alterarSenha(token.toString(), new SenhaAtualizacaoRequest("a", "b")));
        status(HttpStatus.FORBIDDEN, () -> service.excluir(token.toString(), new ContaExclusaoRequest("a")));
        verifyNoInteractions(auditoria, encoder);
        verify(estudantes, never()).delete(any());
        verify(estudantes, never()).flush();
    }

    @Test
    void principalInvalidoOuContaExcluidaNaoAutentica() {
        status(HttpStatus.UNAUTHORIZED, () -> service.consultar("invalido"));
        status(HttpStatus.UNAUTHORIZED, () -> service.consultar(null));
        status(HttpStatus.UNAUTHORIZED, () -> service.consultar(token.toString()));
        verifyNoInteractions(auditoria);
    }

    @Test
    void edicaoParcialMantemIesESenhaEAuditaUsernameAnterior() {
        bloquear();
        doAnswer(invocation -> {
            assertEquals("ana", estudante.getUsername());
            return null;
        }).when(auditoria).identificarUsuario(estudante);
        var response = service.atualizar(token.toString(), patch());
        assertEquals("ana.nova", response.username());
        assertEquals("456", response.matricula());
        assertEquals("Ana", response.nome());
        assertEquals(5L, response.iesId());
        assertEquals("hash-antigo", estudante.getSenha());
        assertEquals(token, estudante.getToken());
        var ordem = inOrder(auditoria, estudantes);
        ordem.verify(auditoria).identificarUsuario(estudante);
        ordem.verify(estudantes).flush();
    }

    @Test
    void lembreteDiarioComecaLigadoEDesligaSoQuandoPedido() {
        bloquear();
        assertTrue(service.atualizar(token.toString(), patch()).lembreteDiario());
        var desligar = new EstudanteAtualizacaoRequest(null, null, null, null, null, null, null, false);
        assertFalse(service.atualizar(token.toString(), desligar).lembreteDiario());
        assertFalse(estudante.isLembreteDiario());
        assertFalse(service.atualizar(token.toString(), patch()).lembreteDiario());
    }

    @Test
    void unicidadeRetornaConflitoSemOcultarCausa() {
        bloquear();
        doThrow(new DataIntegrityViolationException("unique")).when(estudantes).flush();
        status(HttpStatus.CONFLICT, () -> service.atualizar(token.toString(), patch()));
    }

    @Test
    void senhaIncorretaImpedeTrocaEExclusao() {
        bloquear();
        status(HttpStatus.FORBIDDEN, () -> service.alterarSenha(token.toString(), new SenhaAtualizacaoRequest("errada", "nova")));
        status(HttpStatus.FORBIDDEN, () -> service.excluir(token.toString(), new ContaExclusaoRequest("errada")));
        assertEquals(token, estudante.getToken());
        assertEquals("hash-antigo", estudante.getSenha());
        verifyNoInteractions(auditoria);
        verify(estudantes, never()).delete(any());
        verify(estudantes, never()).flush();
    }

    @Test
    void trocaSenhaRenovaIdentidadeDeTodosOsTokens() {
        bloquear();
        when(encoder.matches(" atual ", "hash-antigo")).thenReturn(true);
        when(encoder.encode(" nova ")).thenReturn("hash-novo");
        service.alterarSenha(token.toString(), new SenhaAtualizacaoRequest(" atual ", " nova "));
        assertNotEquals(token, estudante.getToken());
        assertEquals("hash-novo", estudante.getSenha());
        var ordem = inOrder(auditoria, encoder, estudantes);
        ordem.verify(auditoria).identificarUsuario(estudante);
        ordem.verify(encoder).encode(" nova ");
        ordem.verify(estudantes).flush();
        verify(eventos).publishEvent(
                new SenhaAlterada("ana@example.com", "Ana", LocalDateTime.of(2026, 12, 8, 15, 30)));
    }

    @Test
    void senhaIncorretaNaoAvisaPorEmail() {
        bloquear();
        status(HttpStatus.FORBIDDEN, () -> service.alterarSenha(token.toString(), new SenhaAtualizacaoRequest("errada", "nova")));
        verifyNoInteractions(eventos);
    }

    @Test
    void emailDeOutraContaApontaOCampo() {
        bloquear();
        when(usuarios.existsByEmailIgnoreCaseAndIdNot("outra@example.com", 10L)).thenReturn(true);
        conflito("email", "Este e-mail já está cadastrado.",
                new EstudanteAtualizacaoRequest(" Outra@Example.com ", null, null, null, null, null, null));
    }

    @Test
    void usernameDeOutraContaApontaOCampo() {
        bloquear();
        when(usuarios.existsByUsernameAndIdNot("bia", 10L)).thenReturn(true);
        conflito("username", "Este usuário já está em uso.",
                new EstudanteAtualizacaoRequest(null, " bia ", null, null, null, null, null));
    }

    @Test
    void matriculaDeOutroEstudanteApontaOCampo() {
        bloquear();
        when(estudantes.existsByMatriculaAndIdNot("999", 10L)).thenReturn(true);
        conflito("matricula", "Esta matrícula já está cadastrada.",
                new EstudanteAtualizacaoRequest(null, null, null, " 999 ", null, null, null));
    }

    @Test
    void oProprioEmailEmOutraCaixaNaoConflita() {
        bloquear();
        var resposta = service.atualizar(token.toString(),
                new EstudanteAtualizacaoRequest("ANA@example.com", null, null, null, null, null, null));
        assertEquals("ana@example.com", resposta.email());
        verify(usuarios).existsByEmailIgnoreCaseAndIdNot("ana@example.com", 10L);
    }

    @Test
    void exclusaoExigeSenhaEAuditaAntesDeRemoverEntidade() {
        bloquear();
        when(encoder.matches("atual", "hash-antigo")).thenReturn(true);
        service.excluir(token.toString(), new ContaExclusaoRequest("atual"));
        var ordem = inOrder(auditoria, estudantes);
        ordem.verify(auditoria).identificarUsuario(estudante);
        ordem.verify(estudantes).delete(estudante);
        ordem.verify(estudantes).flush();
        assertEquals(5L, estudante.getIes().getId());
    }

    private void bloquear() {
        when(estudantes.findByTokenForUpdate(token)).thenReturn(Optional.of(estudante));
    }
    private EstudanteAtualizacaoRequest patch() {
        return new EstudanteAtualizacaoRequest(null, " ana.nova ", null, " 456 ", null, null, null);
    }
    private void conflito(String campo, String mensagem, EstudanteAtualizacaoRequest request) {
        var erro = assertThrows(CampoInvalidoException.class, () -> service.atualizar(token.toString(), request));
        assertEquals(HttpStatus.CONFLICT, erro.getStatusCode());
        assertEquals(campo, erro.getCampo());
        assertEquals(mensagem, erro.getReason());
        verify(estudantes, never()).flush();
    }
    private void status(HttpStatus esperado, Runnable action) {
        assertEquals(esperado, assertThrows(ResponseStatusException.class, action::run).getStatusCode());
    }
}
