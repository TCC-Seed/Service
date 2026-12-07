package com.tccseed.tcc_seed.service.formulariobase;

import com.tccseed.tcc_seed.controller.formulariobase.dto.FormularioBaseAvaliacoesResponse;
import com.tccseed.tcc_seed.domain.entity.FormularioBase;
import com.tccseed.tcc_seed.repository.FormularioBaseListProjection;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Function;

public enum FormularioBaseCampo {
  SECAO_AUTOCONHECIMENTO(
      "secaoAutoconhecimento",
      FormularioBaseListProjection::getSecaoAutoconhecimento,
      FormularioBaseAvaliacoesResponse::setSecaoAutoconhecimento,
      FormularioBase::getSecaoAutoconhecimento),
  SECAO_HIDRATACAO(
      "secaoHidratacao",
      FormularioBaseListProjection::getSecaoHidratacao,
      FormularioBaseAvaliacoesResponse::setSecaoHidratacao,
      FormularioBase::getSecaoHidratacao),
  SECAO_EXERCICIOS(
      "secaoExercicios",
      FormularioBaseListProjection::getSecaoExercicios,
      FormularioBaseAvaliacoesResponse::setSecaoExercicios,
      FormularioBase::getSecaoExercicios),
  SECAO_ALIMENTACAO(
      "secaoAlimentacao",
      FormularioBaseListProjection::getSecaoAlimentacao,
      FormularioBaseAvaliacoesResponse::setSecaoAlimentacao,
      FormularioBase::getSecaoAlimentacao),
  SECAO_ACADEMIA(
      "secaoAcademia",
      FormularioBaseListProjection::getSecaoAcademia,
      FormularioBaseAvaliacoesResponse::setSecaoAcademia,
      FormularioBase::getSecaoAcademia),
  SECAO_MENTAL(
      "secaoMental",
      FormularioBaseListProjection::getSecaoMental,
      FormularioBaseAvaliacoesResponse::setSecaoMental,
      FormularioBase::getSecaoMental),
  SECAO_TRABALHO(
      "secaoTrabalho",
      FormularioBaseListProjection::getSecaoTrabalho,
      FormularioBaseAvaliacoesResponse::setSecaoTrabalho,
      FormularioBase::getSecaoTrabalho),
  SECAO_SOCIAL(
      "secaoSocial",
      FormularioBaseListProjection::getSecaoSocial,
      FormularioBaseAvaliacoesResponse::setSecaoSocial,
      FormularioBase::getSecaoSocial),
  SECAO_SONO(
      "secaoSono",
      FormularioBaseListProjection::getSecaoSono,
      FormularioBaseAvaliacoesResponse::setSecaoSono,
      FormularioBase::getSecaoSono),
  SECAO_LAZER(
      "secaoLazer",
      FormularioBaseListProjection::getSecaoLazer,
      FormularioBaseAvaliacoesResponse::setSecaoLazer,
      FormularioBase::getSecaoLazer),
  SECAO_CULTURA(
      "secaoCultura",
      FormularioBaseListProjection::getSecaoCultura,
      FormularioBaseAvaliacoesResponse::setSecaoCultura,
      FormularioBase::getSecaoCultura),
  SECAO_FINANCEIRO(
      "secaoFinanceiro",
      FormularioBaseListProjection::getSecaoFinanceiro,
      FormularioBaseAvaliacoesResponse::setSecaoFinanceiro,
      FormularioBase::getSecaoFinanceiro),
  SECAO_AMOROSO(
      "secaoAmoroso",
      FormularioBaseListProjection::getSecaoAmoroso,
      FormularioBaseAvaliacoesResponse::setSecaoAmoroso,
      FormularioBase::getSecaoAmoroso),
  SECAO_ACESS(
      "secaoAcess",
      FormularioBaseListProjection::getSecaoAcess,
      FormularioBaseAvaliacoesResponse::setSecaoAcess,
      FormularioBase::getSecaoAcess),
  SECAO_BEM_ESTAR(
      "secaoBemEstar",
      FormularioBaseListProjection::getSecaoBemEstar,
      FormularioBaseAvaliacoesResponse::setSecaoBemEstar,
      FormularioBase::getSecaoBemEstar);

  public static final String VALID_VALUES =
      "secaoAutoconhecimento, secaoHidratacao, secaoExercicios, secaoAlimentacao, "
          + "secaoAcademia, secaoMental, secaoTrabalho, secaoSocial, secaoSono, secaoLazer, "
          + "secaoCultura, secaoFinanceiro, secaoAmoroso, secaoAcess, secaoBemEstar";

  private final String nome;
  private final Function<FormularioBaseListProjection, Integer> projetado;
  private final BiConsumer<FormularioBaseAvaliacoesResponse, Integer> setter;
  private final Function<FormularioBase, Integer> entidade;

  FormularioBaseCampo(
      String nome,
      Function<FormularioBaseListProjection, Integer> projetado,
      BiConsumer<FormularioBaseAvaliacoesResponse, Integer> setter,
      Function<FormularioBase, Integer> entidade) {
    this.nome = nome;
    this.projetado = projetado;
    this.setter = setter;
    this.entidade = entidade;
  }

  public String nome() {
    return nome;
  }

  public Integer valor(FormularioBaseListProjection projection) {
    return projetado.apply(projection);
  }

  public Integer valor(FormularioBase formularioBase) {
    return entidade.apply(formularioBase);
  }

  public void incluir(FormularioBaseAvaliacoesResponse response, Integer valor) {
    setter.accept(response, valor);
  }

  public static List<FormularioBaseCampo> todos() {
    return List.of(values());
  }

  public static List<FormularioBaseCampo> parse(String campos) {
    if (campos == null || campos.isBlank()) {
      return todos();
    }
    List<String> nomes = Arrays.stream(campos.split(",", -1)).map(String::trim).toList();
    List<String> invalidos =
        nomes.stream().filter(nome -> localizar(nome) == null).distinct().toList();
    if (!invalidos.isEmpty()) {
      throw new IllegalArgumentException(
          "Campos inválidos: " + invalidos + ". Valores válidos: " + nomesValidos() + ".");
    }
    return nomes.stream().map(FormularioBaseCampo::localizar).distinct().toList();
  }

  public static String nomesValidos() {
    return Arrays.stream(values())
        .map(FormularioBaseCampo::nome)
        .reduce((a, b) -> a + ", " + b)
        .orElse("");
  }

  private static FormularioBaseCampo localizar(String nome) {
    String normalizado = nome.toLowerCase(Locale.ROOT);
    return Arrays.stream(values())
        .filter(campo -> campo.nome.toLowerCase(Locale.ROOT).equals(normalizado))
        .findFirst()
        .orElse(null);
  }
}
