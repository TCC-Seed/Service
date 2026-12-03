package com.tccseed.tcc_seed.config;

import com.tccseed.tcc_seed.domain.entity.Estudante;
import com.tccseed.tcc_seed.domain.enums.TipoUsuario;
import com.tccseed.tcc_seed.repository.UsuarioRepository;
import com.tccseed.tcc_seed.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@SpringBootTest(classes = SecurityConfigErroTest.Aplicacao.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SecurityConfigErroTest {
    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = {DataSourceAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class, DataJpaRepositoriesAutoConfiguration.class})
    @Import({SecurityConfig.class, RotasQueFalham.class})
    static class Aplicacao {}

    @RestController
    static class RotasQueFalham {
        @GetMapping("/teste/nao-encontrado")
        void naoEncontrado() {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        @GetMapping("/teste/proibido")
        void proibido() {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        @GetMapping("/teste/conflito")
        void conflito() {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }

    private static final String JWT_VALIDO = "jwt-valido";

    @MockitoBean JwtService jwtService;
    @MockitoBean UsuarioRepository usuarioRepository;
    @LocalServerPort int porta;

    private final HttpClient cliente = HttpClient.newHttpClient();

    @BeforeEach
    void sessaoDeEstudanteValida() {
        UUID token = UUID.randomUUID();
        Estudante estudante = new Estudante();
        estudante.setToken(token);
        estudante.setTipo(TipoUsuario.ESTUDANTE);
        when(jwtService.validate(JWT_VALIDO))
                .thenReturn(Optional.of(new JwtService.JwtClaims(token, "ROLE_ESTUDANTE")));
        when(usuarioRepository.findByToken(token)).thenReturn(Optional.of(estudante));
    }

    @Test
    void erroDeRotaAutenticadaChegaComOStatusOriginal() throws Exception {
        assertEquals(404, statusDe("/teste/nao-encontrado", JWT_VALIDO));
        assertEquals(403, statusDe("/teste/proibido", JWT_VALIDO));
        assertEquals(409, statusDe("/teste/conflito", JWT_VALIDO));
    }

    @Test
    void rotaPublicaInexistenteRespondeNaoEncontrado() throws Exception {
        assertEquals(404, statusDe("/auth/rota-inexistente", null));
    }

    @Test
    void rotaProtegidaSemSessaoContinuaNaoAutorizada() throws Exception {
        assertEquals(401, statusDe("/teste/nao-encontrado", null));
        assertEquals(401, statusDe("/teste/nao-encontrado", "jwt-invalido"));
    }

    private int statusDe(String caminho, String jwt) throws Exception {
        HttpRequest.Builder requisicao = HttpRequest.newBuilder(
                URI.create("http://localhost:" + porta + caminho)).GET();
        if (jwt != null) {
            requisicao.header("Cookie", "seed_cookie=" + jwt);
        }
        return cliente.send(requisicao.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
