package com.tccseed.tcc_seed.controller.publicacao.dto;

import com.tccseed.tcc_seed.domain.entity.Publicacao;
import java.time.LocalDate;
import java.util.List;

public record PublicacaoResponse(
    Long id,
    String titulo,
    String descricao,
    LocalDate dataPublicacao,
    List<String> categorias,
    Long imagemVersao) {

  public PublicacaoResponse {
    categorias = categorias == null ? List.of() : List.copyOf(categorias);
  }

  public static PublicacaoResponse from(Publicacao publicacao, Long imagemVersao) {
    return new PublicacaoResponse(
        publicacao.getId(),
        publicacao.getTitulo(),
        publicacao.getDescricao(),
        publicacao.getDataPublicacao(),
        publicacao.getCategorias().stream().sorted().toList(),
        imagemVersao);
  }
}
