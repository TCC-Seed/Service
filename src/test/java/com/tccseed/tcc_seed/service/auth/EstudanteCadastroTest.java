package com.tccseed.tcc_seed.service.auth;

import com.tccseed.tcc_seed.controller.auth.dto.EstudanteCadastroRequest;
import com.tccseed.tcc_seed.domain.entity.Estudante;
import com.tccseed.tcc_seed.domain.entity.Ies;
import com.tccseed.tcc_seed.domain.enums.TipoUsuario;
import com.tccseed.tcc_seed.exception.CampoInvalidoException;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.FuncionarioRepository;
import com.tccseed.tcc_seed.repository.UsuarioRepository;
import com.tccseed.tcc_seed.security.JwtService;
import com.tccseed.tcc_seed.service.auditoria.AuditoriaService;
import com.tccseed.tcc_seed.service.ies.IesService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EstudanteCadastroTest {
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private EstudanteRepository estudanteRepository;
    @Mock private FuncionarioRepository funcionarioRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private IesService iesService;
    @Mock private AuditoriaService auditoriaService;
    private AuthService service;

    @BeforeEach
    void preparar() {
        service = comRelogio(Instant.parse("2026-12-05T15:00:00Z"));
    }

    private AuthService comRelogio(Instant agora) {
        return new AuthService(usuarioRepository, estudanteRepository, funcionarioRepository,
                passwordEncoder, jwtService, iesService, auditoriaService,
                Clock.fixed(agora, ZoneId.of("America/Sao_Paulo")));
    }

    private EstudanteCadastroRequest nascidoEm(LocalDate nascimento) {
        return new EstudanteCadastroRequest("ana@example.com", "ana", "senha", "Ana Silva", "20260001",
                nascimento, "Brasil", 3L, "2026-12-05");
    }

    private void cadastroPermitido() {
        when(passwordEncoder.encode("senha")).thenReturn("hash");
        when(iesService.obterParaCadastroEstudante(3L)).thenReturn(new Ies());
        when(estudanteRepository.saveAndFlush(any(Estudante.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void cadastroGuardaAVersaoEADataDoAceiteDoAviso() {
        cadastroPermitido();

        service.cadastrarEstudante(nascidoEm(LocalDate.of(2000, 1, 1)));

        verify(estudanteRepository).saveAndFlush(argThat(estudante ->
                "2026-12-05".equals(estudante.getVersaoAvisoPrivacidade())
                        && OffsetDateTime.parse("2026-12-05T12:00:00-03:00")
                                .isEqual(estudante.getAceitePrivacidadeEm())));
    }

    @Test
    void quemFazDezoitoAnosHojePodeSeCadastrar() {
        cadastroPermitido();
        assertDoesNotThrow(() -> service.cadastrarEstudante(nascidoEm(LocalDate.of(2008, 12, 5))));
    }

    @Test
    void adultoPodeSeCadastrar() {
        cadastroPermitido();
        assertDoesNotThrow(() -> service.cadastrarEstudante(nascidoEm(LocalDate.of(1990, 1, 1))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2008-12-06", "2027-01-01"})
    void menorDeDezoitoAnosOuDataFuturaImpedeCadastro(String nascimento) {
        CampoInvalidoException erro = assertThrows(CampoInvalidoException.class,
                () -> service.cadastrarEstudante(nascidoEm(LocalDate.parse(nascimento))));

        assertEquals(400, erro.getStatusCode().value());
        assertEquals("nascimento", erro.getCampo());
        assertEquals("É preciso ter 18 anos ou mais para usar o Seed.", erro.getReason());
        verify(estudanteRepository, never()).saveAndFlush(any());
    }

    @Test
    void idadeUsaODiaDeBrasilia() {
        AuthService meiaNoiteEmUtc = comRelogio(Instant.parse("2026-12-06T01:00:00Z"));

        CampoInvalidoException erro = assertThrows(CampoInvalidoException.class,
                () -> meiaNoiteEmUtc.cadastrarEstudante(nascidoEm(LocalDate.of(2008, 12, 6))));

        assertEquals("nascimento", erro.getCampo());
    }

    @Test
    void cadastraEstudanteComCamposNormalizadosESenhaCodificada() {
        EstudanteCadastroRequest request = new EstudanteCadastroRequest(
                " Ana@Example.com ", " ana ", "senha", " Ana Silva ", " 20260001 ",
                LocalDate.of(2003, 2, 14), " Brasil ", 3L, "2026-12-05");
        Ies ies = new Ies();
        ies.setId(3L);
        when(usuarioRepository.existsByEmailIgnoreCase("ana@example.com")).thenReturn(false);
        when(usuarioRepository.existsByUsername("ana")).thenReturn(false);
        when(estudanteRepository.existsByMatricula("20260001")).thenReturn(false);
        when(passwordEncoder.encode("senha")).thenReturn("hash");
        when(iesService.obterParaCadastroEstudante(3L)).thenReturn(ies);
        when(estudanteRepository.saveAndFlush(any(Estudante.class))).thenAnswer(invocation -> {
            Estudante salvo = invocation.getArgument(0);
            salvo.setId(9L);
            return salvo;
        });

        var response = service.cadastrarEstudante(request);

        assertEquals(9L, response.id());
        assertEquals("ana@example.com", response.email());
        assertEquals("ana", response.username());
        assertEquals(TipoUsuario.ESTUDANTE, response.tipo());
        verify(auditoriaService).identificarCadastroPublico();
        verify(estudanteRepository).saveAndFlush(argThat(estudante ->
                estudante.getNome().equals("Ana Silva")
                        && estudante.getMatricula().equals("20260001")
                        && estudante.getPaisOrigem().equals("Brasil")
                        && estudante.getSenha().equals("hash")
                        && estudante.getIes() == ies));
    }

    @Test
    void matriculaDuplicadaImpedeCadastro() {
        EstudanteCadastroRequest request = new EstudanteCadastroRequest(
                "ana@example.com", "ana", "senha", "Ana Silva", "20260001",
                LocalDate.of(2003, 2, 14), "Brasil", 3L, "2026-12-05");
        when(usuarioRepository.existsByEmailIgnoreCase("ana@example.com")).thenReturn(false);
        when(usuarioRepository.existsByUsername("ana")).thenReturn(false);
        when(estudanteRepository.existsByMatricula("20260001")).thenReturn(true);

        CampoInvalidoException error = assertThrows(CampoInvalidoException.class,
                () -> service.cadastrarEstudante(request));

        assertEquals(409, error.getStatusCode().value());
        assertEquals("matricula", error.getCampo());
        assertEquals("Esta matrícula já está cadastrada.", error.getReason());
        verify(estudanteRepository, never()).saveAndFlush(any());
        verifyNoInteractions(iesService, passwordEncoder);
    }

    @Test
    void emailDuplicadoInformaOCampo() {
        EstudanteCadastroRequest request = new EstudanteCadastroRequest(
                "Ana@Example.com", "ana", "senha", "Ana Silva", "20260001",
                LocalDate.of(2003, 2, 14), "Brasil", 3L, "2026-12-05");
        when(usuarioRepository.existsByEmailIgnoreCase("ana@example.com")).thenReturn(true);

        CampoInvalidoException error = assertThrows(CampoInvalidoException.class,
                () -> service.cadastrarEstudante(request));

        assertEquals(409, error.getStatusCode().value());
        assertEquals("email", error.getCampo());
        assertEquals("Este e-mail já está cadastrado.", error.getReason());
    }

    @Test
    void corridaNoBancoContinuaConflitoSemCampo() {
        EstudanteCadastroRequest request = new EstudanteCadastroRequest(
                "ana@example.com", "ana", "senha", "Ana Silva", "20260001",
                LocalDate.of(2003, 2, 14), "Brasil", 3L, "2026-12-05");
        when(passwordEncoder.encode("senha")).thenReturn("hash");
        when(iesService.obterParaCadastroEstudante(3L)).thenReturn(new Ies());
        when(estudanteRepository.saveAndFlush(any(Estudante.class)))
                .thenThrow(new DataIntegrityViolationException("duplicado"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.cadastrarEstudante(request));

        assertEquals(409, error.getStatusCode().value());
        assertFalse(error instanceof CampoInvalidoException);
    }
}
