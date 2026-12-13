package com.tccseed.tcc_seed.repository;

import java.time.Instant;

public interface ImagemPublicacaoVersaoProjection {
  Long getIdPublicacao();

  Instant getAtualizadaEm();
}
