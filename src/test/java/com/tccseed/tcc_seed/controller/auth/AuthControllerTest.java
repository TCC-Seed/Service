package com.tccseed.tcc_seed.controller.auth;

import com.tccseed.tcc_seed.controller.auth.dto.FuncionarioCadastroResponse;
import com.tccseed.tcc_seed.controller.auth.dto.LoginRequest;
import com.tccseed.tcc_seed.controller.auth.dto.UsuarioResponse;
import com.tccseed.tcc_seed.domain.enums.TipoUsuario;
import com.tccseed.tcc_seed.exception.ApiExceptionHandler;
import com.tccseed.tcc_seed.service.auth.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import jakarta.servlet.http.Cookie;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthControllerTest {
    AuthService service;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(AuthService.class);
        mvc = MockMvcBuilders.standaloneSetup(new AuthController(service))
                .setControllerAdvice(new ApiExceptionHandler()).build();
    }

    @Test
    void aceitaUsernameSemEmailERetornaCookie() throws Exception {
        when(service.autenticar(new LoginRequest("joao", "senha")))
                .thenReturn(new AuthService.LoginResult(
                        new UsuarioResponse(1L, "joao@example.com", "joao", TipoUsuario.FUNCIONARIO), "jwt"));
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"joao\",\"senha\":\"senha\"}"))
                .andExpect(status().isOk()).andExpect(cookie().value("seed_cookie", "jwt"))
                .andExpect(cookie().httpOnly("seed_cookie", true))
                .andExpect(jsonPath("$.username").value("joao"));
    }

    @Test
    void logoutApagaOCookieDeSessaoComOsMesmosAtributosDoLogin() throws Exception {
        mvc.perform(post("/auth/logout").cookie(new Cookie("seed_cookie", "jwt")))
                .andExpect(status().isNoContent())
                .andExpect(cookie().value("seed_cookie", ""))
                .andExpect(cookie().maxAge("seed_cookie", 0))
                .andExpect(cookie().httpOnly("seed_cookie", true))
                .andExpect(cookie().secure("seed_cookie", true))
                .andExpect(cookie().sameSite("seed_cookie", "Lax"))
                .andExpect(cookie().path("seed_cookie", "/"))
                .andExpect(header().string("Cache-Control", "no-store"));
        verifyNoInteractions(service);
    }

    @Test
    void logoutSemCookieTambemResponde204() throws Exception {
        mvc.perform(post("/auth/logout"))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("seed_cookie", 0));
    }

    @Test
    void cadastroDeFuncionarioDevolveAChaveDaIesCriada() throws Exception {
        when(service.cadastrarFuncionario(any())).thenReturn(new FuncionarioCadastroResponse(
                5L, "rui@example.com", "rui", TipoUsuario.FUNCIONARIO, "chave-nova"));
        mvc.perform(post("/auth/cadastro/funcionario").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"rui@example.com\",\"username\":\"rui\",\"senha\":\"senha123\","
                        + "\"nome\":\"Rui\",\"formacao\":\"Psicologia\",\"novaIes\":{\"nome\":\"IES\"},"
                        + "\"versaoAvisoPrivacidade\":\"2026-12-05\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("FUNCIONARIO"))
                .andExpect(jsonPath("$.chaveIes").value("chave-nova"));
    }

    @Test
    void cadastroExigeAVersaoDoAvisoDePrivacidadeNoFormatoDeData() throws Exception {
        String base = "{\"email\":\"ana@example.com\",\"username\":\"ana\",\"senha\":\"senha123\","
                + "\"nome\":\"Ana\",\"matricula\":\"1\",\"nascimento\":\"2000-01-01\","
                + "\"paisOrigem\":\"Brasil\",\"iesId\":1";
        for (String json : new String[]{base + "}", base + ",\"versaoAvisoPrivacidade\":\"v1\"}",
                base + ",\"versaoAvisoPrivacidade\":\" \"}"}) {
            mvc.perform(post("/auth/cadastro/estudante").contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.versaoAvisoPrivacidade").exists());
        }
        verifyNoInteractions(service);
    }

    @Test
    void rejeitaLoginAntigoENomeVazioOuLongoESenhaAusente() throws Exception {
        for (String json : new String[]{
                "{\"email\":\"joao@example.com\",\"senha\":\"senha\"}",
                "{\"username\":\" \",\"senha\":\"senha\"}",
                "{\"username\":\"" + "a".repeat(51) + "\",\"senha\":\"senha\"}",
                "{\"username\":\"joao\"}"}) {
            mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(service);
    }
}
