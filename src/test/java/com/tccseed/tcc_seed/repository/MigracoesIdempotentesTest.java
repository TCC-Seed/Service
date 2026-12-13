package com.tccseed.tcc_seed.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ClassPathResource;

@ExtendWith(MockitoExtension.class)
class MigracoesIdempotentesTest {

  @Mock private DataSource dataSource;
  @Mock private Connection conexao;
  @Mock private DatabaseMetaData metadados;
  @Mock private Statement comando;
  @Mock private ResultSet tabelas;

  @Test
  void noPostgresqlAplicaOScriptEFechaAConexao() throws SQLException {
    when(dataSource.getConnection()).thenReturn(conexao);
    when(conexao.getMetaData()).thenReturn(metadados);
    when(metadados.getDatabaseProductName()).thenReturn("PostgreSQL");
    when(metadados.getTables(isNull(), isNull(), eq("usuario"), any())).thenReturn(tabelas);
    when(tabelas.next()).thenReturn(true);
    when(conexao.createStatement()).thenReturn(comando);
    lenient().when(comando.getUpdateCount()).thenReturn(-1);

    new MigracoesIdempotentes(dataSource).afterPropertiesSet();

    verify(comando, atLeastOnce()).execute(anyString());
    verify(conexao).close();
  }

  @Test
  void bancoSemOSchemaDoSeedNaoRecebeNada() throws SQLException {
    when(dataSource.getConnection()).thenReturn(conexao);
    when(conexao.getMetaData()).thenReturn(metadados);
    when(metadados.getDatabaseProductName()).thenReturn("PostgreSQL");
    when(metadados.getTables(isNull(), isNull(), eq("usuario"), any())).thenReturn(tabelas);
    when(tabelas.next()).thenReturn(false);

    new MigracoesIdempotentes(dataSource).afterPropertiesSet();

    verify(conexao, never()).createStatement();
    verify(tabelas).close();
    verify(conexao).close();
  }

  @Test
  void foraDoPostgresqlNaoAplicaNada() throws SQLException {
    when(dataSource.getConnection()).thenReturn(conexao);
    when(conexao.getMetaData()).thenReturn(metadados);
    when(metadados.getDatabaseProductName()).thenReturn("H2");

    new MigracoesIdempotentes(dataSource).afterPropertiesSet();

    verify(conexao, never()).createStatement();
    verify(conexao).close();
  }

  @Test
  void todoComandoDoScriptPodeRodarMaisDeUmaVez() throws IOException {
    String script =
        new ClassPathResource(MigracoesIdempotentes.SCRIPT)
            .getContentAsString(StandardCharsets.UTF_8);
    List<String> comandos =
        Arrays.stream(script.split(";")).map(String::strip).filter(c -> !c.isEmpty()).toList();

    assertThat(comandos)
        .isNotEmpty()
        .allSatisfy(c -> assertThat(c).containsIgnoringCase("IF NOT EXISTS"))
        .noneSatisfy(c -> assertThat(c).containsIgnoringCase("DROP"))
        .noneSatisfy(c -> assertThat(c).containsIgnoringCase("DELETE FROM"))
        .noneSatisfy(c -> assertThat(c).containsIgnoringCase("TRUNCATE"))
        .noneSatisfy(c -> assertThat(c).startsWithIgnoringCase("UPDATE"));
  }
}
