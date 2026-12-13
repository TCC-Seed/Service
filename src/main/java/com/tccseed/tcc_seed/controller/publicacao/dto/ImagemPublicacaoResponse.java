package com.tccseed.tcc_seed.controller.publicacao.dto;

import java.util.Arrays;
import java.util.Objects;

public record ImagemPublicacaoResponse(String tipo, byte[] conteudo) {

  @Override
  public boolean equals(Object outro) {
    return outro instanceof ImagemPublicacaoResponse imagem
        && Objects.equals(tipo, imagem.tipo)
        && Arrays.equals(conteudo, imagem.conteudo);
  }

  @Override
  public int hashCode() {
    return 31 * Objects.hashCode(tipo) + Arrays.hashCode(conteudo);
  }

  @Override
  public String toString() {
    return "ImagemPublicacaoResponse[tipo="
        + tipo
        + ", bytes="
        + (conteudo == null ? 0 : conteudo.length)
        + "]";
  }
}
