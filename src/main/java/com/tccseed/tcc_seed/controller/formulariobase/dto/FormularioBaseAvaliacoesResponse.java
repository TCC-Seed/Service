package com.tccseed.tcc_seed.controller.formulariobase.dto;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(
    name = "FormularioBaseAvaliacoes",
    description =
        "Somente os campos de avaliação selecionados são incluídos; cada nota pode ser nula ou variar de 1 a 5.")
public class FormularioBaseAvaliacoesResponse {
  private Long id;
  private LocalDate dataPreenchimento;
  private Integer secaoAutoconhecimento;
  private Integer secaoHidratacao;
  private Integer secaoExercicios;
  private Integer secaoAlimentacao;
  private Integer secaoAcademia;
  private Integer secaoMental;
  private Integer secaoTrabalho;
  private Integer secaoSocial;
  private Integer secaoSono;
  private Integer secaoLazer;
  private Integer secaoCultura;
  private Integer secaoFinanceiro;
  private Integer secaoAmoroso;
  private Integer secaoAcess;
  private Integer secaoBemEstar;
  private final Map<String, Integer> avaliacoesSelecionadas = new LinkedHashMap<>();

  @JsonAnyGetter
  @JsonInclude(value = JsonInclude.Include.ALWAYS, content = JsonInclude.Include.ALWAYS)
  public Map<String, Integer> getAvaliacoesSelecionadas() {
    return Collections.unmodifiableMap(new LinkedHashMap<>(avaliacoesSelecionadas));
  }

  @JsonIgnore
  public Integer getSecaoAutoconhecimento() {
    return secaoAutoconhecimento;
  }

  public void setSecaoAutoconhecimento(Integer value) {
    secaoAutoconhecimento = value;
    avaliacoesSelecionadas.put("secaoAutoconhecimento", value);
  }

  @JsonIgnore
  public Integer getSecaoHidratacao() {
    return secaoHidratacao;
  }

  public void setSecaoHidratacao(Integer value) {
    secaoHidratacao = value;
    avaliacoesSelecionadas.put("secaoHidratacao", value);
  }

  @JsonIgnore
  public Integer getSecaoExercicios() {
    return secaoExercicios;
  }

  public void setSecaoExercicios(Integer value) {
    secaoExercicios = value;
    avaliacoesSelecionadas.put("secaoExercicios", value);
  }

  @JsonIgnore
  public Integer getSecaoAlimentacao() {
    return secaoAlimentacao;
  }

  public void setSecaoAlimentacao(Integer value) {
    secaoAlimentacao = value;
    avaliacoesSelecionadas.put("secaoAlimentacao", value);
  }

  @JsonIgnore
  public Integer getSecaoAcademia() {
    return secaoAcademia;
  }

  public void setSecaoAcademia(Integer value) {
    secaoAcademia = value;
    avaliacoesSelecionadas.put("secaoAcademia", value);
  }

  @JsonIgnore
  public Integer getSecaoMental() {
    return secaoMental;
  }

  public void setSecaoMental(Integer value) {
    secaoMental = value;
    avaliacoesSelecionadas.put("secaoMental", value);
  }

  @JsonIgnore
  public Integer getSecaoTrabalho() {
    return secaoTrabalho;
  }

  public void setSecaoTrabalho(Integer value) {
    secaoTrabalho = value;
    avaliacoesSelecionadas.put("secaoTrabalho", value);
  }

  @JsonIgnore
  public Integer getSecaoSocial() {
    return secaoSocial;
  }

  public void setSecaoSocial(Integer value) {
    secaoSocial = value;
    avaliacoesSelecionadas.put("secaoSocial", value);
  }

  @JsonIgnore
  public Integer getSecaoSono() {
    return secaoSono;
  }

  public void setSecaoSono(Integer value) {
    secaoSono = value;
    avaliacoesSelecionadas.put("secaoSono", value);
  }

  @JsonIgnore
  public Integer getSecaoLazer() {
    return secaoLazer;
  }

  public void setSecaoLazer(Integer value) {
    secaoLazer = value;
    avaliacoesSelecionadas.put("secaoLazer", value);
  }

  @JsonIgnore
  public Integer getSecaoCultura() {
    return secaoCultura;
  }

  public void setSecaoCultura(Integer value) {
    secaoCultura = value;
    avaliacoesSelecionadas.put("secaoCultura", value);
  }

  @JsonIgnore
  public Integer getSecaoFinanceiro() {
    return secaoFinanceiro;
  }

  public void setSecaoFinanceiro(Integer value) {
    secaoFinanceiro = value;
    avaliacoesSelecionadas.put("secaoFinanceiro", value);
  }

  @JsonIgnore
  public Integer getSecaoAmoroso() {
    return secaoAmoroso;
  }

  public void setSecaoAmoroso(Integer value) {
    secaoAmoroso = value;
    avaliacoesSelecionadas.put("secaoAmoroso", value);
  }

  @JsonIgnore
  public Integer getSecaoAcess() {
    return secaoAcess;
  }

  public void setSecaoAcess(Integer value) {
    secaoAcess = value;
    avaliacoesSelecionadas.put("secaoAcess", value);
  }

  @JsonIgnore
  public Integer getSecaoBemEstar() {
    return secaoBemEstar;
  }

  public void setSecaoBemEstar(Integer value) {
    secaoBemEstar = value;
    avaliacoesSelecionadas.put("secaoBemEstar", value);
  }

  public FormularioBaseAvaliacoesResponse(Long id, LocalDate dataPreenchimento) {
    this.id = id;
    this.dataPreenchimento = dataPreenchimento;
  }
}
