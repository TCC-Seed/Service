package com.tccseed.tcc_seed.repository;

import java.time.LocalDate;
import java.util.UUID;

public interface FormularioBaseListProjection {
  Long getId();

  UUID getToken();

  LocalDate getDataPreenchimento();

  String getAnotacao();

  Integer getSecaoAutoconhecimento();

  Integer getSecaoHidratacao();

  Integer getSecaoExercicios();

  Integer getSecaoAlimentacao();

  Integer getSecaoAcademia();

  Integer getSecaoMental();

  Integer getSecaoTrabalho();

  Integer getSecaoSocial();

  Integer getSecaoSono();

  Integer getSecaoLazer();

  Integer getSecaoCultura();

  Integer getSecaoFinanceiro();

  Integer getSecaoAmoroso();

  Integer getSecaoAcess();

  Integer getSecaoBemEstar();
}
