package com.tccseed.tcc_seed.repository;

import java.sql.Connection;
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

  private final DataSource dataSource;

  public MigracoesIdempotentes(DataSource dataSource) {
    this.dataSource = dataSource;
  }

  @Override
  public void afterPropertiesSet() throws SQLException {
    try (Connection conexao = dataSource.getConnection()) {
      if (!POSTGRESQL.equals(conexao.getMetaData().getDatabaseProductName())) {
        return;
      }
      ScriptUtils.executeSqlScript(conexao, new ClassPathResource(SCRIPT));
    }
  }
}
