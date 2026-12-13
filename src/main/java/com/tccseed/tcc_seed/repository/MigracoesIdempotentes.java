package com.tccseed.tcc_seed.repository;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;

@Component
public class MigracoesIdempotentes implements InitializingBean {

  static final String SCRIPT = "db/migracoes-idempotentes.sql";
  private static final String POSTGRESQL = "PostgreSQL";
  private static final String TABELA_DO_SCHEMA = "usuario";

  private final DataSource dataSource;

  public MigracoesIdempotentes(DataSource dataSource) {
    this.dataSource = dataSource;
  }

  @Override
  public void afterPropertiesSet() throws SQLException {
    try (Connection conexao = dataSource.getConnection()) {
      if (!POSTGRESQL.equals(conexao.getMetaData().getDatabaseProductName())
          || !temOSchema(conexao)) {
        return;
      }
      ScriptUtils.executeSqlScript(conexao, new ClassPathResource(SCRIPT));
    }
  }

  private static boolean temOSchema(Connection conexao) throws SQLException {
    try (ResultSet tabelas =
        conexao.getMetaData().getTables(null, null, TABELA_DO_SCHEMA, new String[] {"TABLE"})) {
      return tabelas.next();
    }
  }
}
