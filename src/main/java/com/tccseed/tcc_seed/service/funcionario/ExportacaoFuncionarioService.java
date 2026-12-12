package com.tccseed.tcc_seed.service.funcionario;

import com.tccseed.tcc_seed.domain.entity.FormularioBase;
import com.tccseed.tcc_seed.domain.entity.FormularioPersonalizado;
import com.tccseed.tcc_seed.domain.entity.ItemRespostaFormularioPersonalizado;
import com.tccseed.tcc_seed.domain.entity.PerguntaFormularioPersonalizado;
import com.tccseed.tcc_seed.domain.entity.RespostaFormularioPersonalizado;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.FormularioBaseRepository;
import com.tccseed.tcc_seed.repository.FormularioPerguntaRepository;
import com.tccseed.tcc_seed.repository.FormularioPersonalizadoRepository;
import com.tccseed.tcc_seed.repository.FuncionarioRepository;
import com.tccseed.tcc_seed.repository.ItemRespostaFormularioPersonalizadoRepository;
import com.tccseed.tcc_seed.repository.RespostaFormularioPersonalizadoRepository;
import java.io.IOException;
import java.io.OutputStream;
import java.security.SecureRandom;
import java.text.Normalizer;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.zip.ZipOutputStream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ExportacaoFuncionarioService {
  private static final int PAGE_SIZE = 500;
  private static final Pattern INVALID_SLUG_CHARACTERS = Pattern.compile("[^a-z0-9]+");
  private static final SecureRandom ALEATORIO = new SecureRandom();

  private static final List<String> ESTUDANTE_HEADERS =
      List.of("codigo_estudante", "nascimento", "genero", "pais_origem");
  private static final List<String> FUNCIONARIO_HEADERS = List.of("id", "nome", "formacao");
  private static final List<String> FORMULARIO_BASE_HEADERS =
      List.of(
          "id",
          "codigo_estudante",
          "data_preenchimento",
          "secao_autoconhecimento",
          "secao_hidratacao",
          "secao_exercicios",
          "secao_alimentacao",
          "secao_academia",
          "secao_mental",
          "secao_trabalho",
          "secao_social",
          "secao_sono",
          "secao_lazer",
          "secao_cultura",
          "secao_financeiro",
          "secao_amoroso",
          "secao_acess",
          "secao_bem_estar",
          "anotacao");

  private static final Map<String, List<String>> CUSTOM_HEADERS =
      Map.of(
          "formulario.csv",
          List.of("id", "titulo", "quantidade_perguntas", "status_resposta"),
          "respostas.csv",
          List.of("id", "codigo_estudante", "data_preenchimento", "preenchida"),
          "perguntas.csv",
          List.of("id_formulario", "id_pergunta", "enunciado"),
          "itens_resposta.csv",
          List.of("id_resposta", "id_pergunta", "resposta"));

  private final EstudanteRepository estudanteRepository;
  private final FuncionarioRepository funcionarioRepository;
  private final FormularioBaseRepository formularioBaseRepository;
  private final FormularioPersonalizadoRepository formularioRepository;
  private final FormularioPerguntaRepository perguntaVinculoRepository;
  private final RespostaFormularioPersonalizadoRepository respostaRepository;
  private final ItemRespostaFormularioPersonalizadoRepository itemRepository;
  private final Clock clock;

  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public void escreverZip(String token, OutputStream output) throws IOException {
    Long iesId = localizarIes(token);
    ZipOutputStream zip = new ZipOutputStream(output);
    CsvZipWriter csv = new CsvZipWriter(zip);
    Codigos codigos = new Codigos();
    escreverEstudantes(csv, iesId, codigos);
    escreverFuncionarios(csv, iesId);
    escreverFormulariosBase(csv, iesId, codigos);
    escreverFormulariosPersonalizados(csv, iesId, codigos);
    zip.finish();
    zip.flush();
  }

  @Transactional(readOnly = true)
  public Long obterIesId(String token) {
    return localizarIes(token);
  }

  private Long localizarIes(String token) {
    try {
      return funcionarioRepository
          .findIesIdByToken(UUID.fromString(token))
          .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
    } catch (IllegalArgumentException exception) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Perfil de funcionário obrigatório.");
    }
  }

  private void escreverEstudantes(CsvZipWriter csv, Long iesId, Codigos codigos)
      throws IOException {
    csv.start("estudantes.csv", ESTUDANTE_HEADERS);
    percorrer(
        estudanteRepository.findByIesId(iesId, pageable()),
        pageRequest -> estudanteRepository.findByIesId(iesId, pageRequest),
        estudante ->
            csv.row(
                codigos.de(estudante.getId()),
                estudante.getNascimento(),
                estudante.getGenero() == null ? null : estudante.getGenero().getValor(),
                estudante.getPaisOrigem()));
    csv.end();
  }

  private void escreverFuncionarios(CsvZipWriter csv, Long iesId) throws IOException {
    csv.start("funcionarios.csv", FUNCIONARIO_HEADERS);
    percorrer(
        funcionarioRepository.findByIesId(iesId, pageable()),
        pageRequest -> funcionarioRepository.findByIesId(iesId, pageRequest),
        funcionario ->
            csv.row(funcionario.getId(), funcionario.getNome(), funcionario.getFormacao()));
    csv.end();
  }

  private void escreverFormulariosBase(CsvZipWriter csv, Long iesId, Codigos codigos)
      throws IOException {
    csv.start("formularios_base/respostas.csv", FORMULARIO_BASE_HEADERS);
    percorrer(
        formularioBaseRepository.findAllByIesId(iesId, pageable()),
        pageRequest -> formularioBaseRepository.findAllByIesId(iesId, pageRequest),
        resposta -> escreverRespostaBase(csv, resposta, codigos));
    csv.end();
  }

  private void escreverRespostaBase(CsvZipWriter csv, FormularioBase resposta, Codigos codigos)
      throws IOException {
    csv.row(
        resposta.getId(),
        codigos.de(resposta.getEstudante().getId()),
        resposta.getDataPreenchimento(),
        resposta.getSecaoAutoconhecimento(),
        resposta.getSecaoHidratacao(),
        resposta.getSecaoExercicios(),
        resposta.getSecaoAlimentacao(),
        resposta.getSecaoAcademia(),
        resposta.getSecaoMental(),
        resposta.getSecaoTrabalho(),
        resposta.getSecaoSocial(),
        resposta.getSecaoSono(),
        resposta.getSecaoLazer(),
        resposta.getSecaoCultura(),
        resposta.getSecaoFinanceiro(),
        resposta.getSecaoAmoroso(),
        resposta.getSecaoAcess(),
        resposta.getSecaoBemEstar(),
        resposta.getAnotacao());
  }

  private void escreverFormulariosPersonalizados(CsvZipWriter csv, Long iesId, Codigos codigos)
      throws IOException {
    percorrer(
        formularioRepository.findAllByIesId(iesId, pageable()),
        pageRequest -> formularioRepository.findAllByIesId(iesId, pageRequest),
        formulario -> escreverFormularioPersonalizado(csv, iesId, formulario, codigos));
  }

  private void escreverFormularioPersonalizado(
      CsvZipWriter csv, Long iesId, FormularioPersonalizado formulario, Codigos codigos)
      throws IOException {
    String base =
        "formularios_personalizados/"
            + formulario.getId()
            + "-"
            + slug(formulario.getTitulo())
            + "/";
    csv.start(base + "formulario.csv", CUSTOM_HEADERS.get("formulario.csv"));
    csv.row(
        formulario.getId(),
        formulario.getTitulo(),
        perguntaVinculoRepository.countByFormularioId(formulario.getId()),
        "nao_respondido");
    csv.end();

    csv.start(base + "respostas.csv", CUSTOM_HEADERS.get("respostas.csv"));
    escreverTentativasCompletas(csv, formulario.getId(), iesId, null, codigos);
    csv.end();

    csv.start(base + "perguntas.csv", CUSTOM_HEADERS.get("perguntas.csv"));
    for (PerguntaFormularioPersonalizado pergunta :
        perguntaVinculoRepository.findPerguntasByFormularioId(formulario.getId())) {
      csv.row(formulario.getId(), pergunta.getId(), pergunta.getEnunciado());
    }
    csv.end();

    csv.start(base + "itens_resposta.csv", CUSTOM_HEADERS.get("itens_resposta.csv"));
    escreverTentativasCompletas(csv, formulario.getId(), iesId, csv, codigos);
    csv.end();
  }

  private void escreverTentativasCompletas(
      CsvZipWriter csv, Long formularioId, Long iesId, CsvZipWriter itensCsv, Codigos codigos)
      throws IOException {
    Page<RespostaFormularioPersonalizado> page =
        respostaRepository.findByFormularioAndIes(formularioId, iesId, pageable());
    while (true) {
      List<RespostaFormularioPersonalizado> respostas = page.getContent();
      List<Long> ids = respostas.stream().map(RespostaFormularioPersonalizado::getId).toList();
      Map<Long, List<ItemRespostaFormularioPersonalizado>> itens = carregarItens(ids);
      long quantidadePerguntas = perguntaVinculoRepository.countByFormularioId(formularioId);
      for (RespostaFormularioPersonalizado resposta : respostas) {
        List<ItemRespostaFormularioPersonalizado> respostaItens =
            itens.getOrDefault(resposta.getId(), List.of());
        boolean completa =
            quantidadePerguntas > 0
                && respostaItens.stream()
                        .filter(item -> item.getResposta() != null && !item.getResposta().isBlank())
                        .count()
                    >= quantidadePerguntas;
        if (completa) {
          if (itensCsv == null) {
            csv.row(
                resposta.getId(),
                codigos.de(resposta.getUsuario().getId()),
                resposta.getDataPreenchimento(),
                true);
          } else {
            for (ItemRespostaFormularioPersonalizado item : respostaItens) {
              itensCsv.row(resposta.getId(), item.getPergunta().getId(), item.getResposta());
            }
          }
        }
      }
      if (!page.hasNext()) {
        return;
      }
      page = respostaRepository.findByFormularioAndIes(formularioId, iesId, page.nextPageable());
    }
  }

  private Map<Long, List<ItemRespostaFormularioPersonalizado>> carregarItens(List<Long> ids) {
    if (ids.isEmpty()) {
      return Map.of();
    }
    Map<Long, List<ItemRespostaFormularioPersonalizado>> itens = new java.util.LinkedHashMap<>();
    itemRepository
        .findWithPerguntasByRespostaIds(ids)
        .forEach(
            item ->
                itens
                    .computeIfAbsent(
                        item.getRespostaFormulario().getId(), ignored -> new ArrayList<>())
                    .add(item));
    return itens;
  }

  private <T> void percorrer(Page<T> page, PageFinder<T> finder, RowWriter<T> rowWriter)
      throws IOException {
    while (true) {
      for (T item : page.getContent()) {
        rowWriter.write(item);
      }
      if (!page.hasNext()) {
        return;
      }
      page = finder.find(page.nextPageable());
    }
  }

  private PageRequest pageable() {
    return PageRequest.of(0, PAGE_SIZE, Sort.by(Sort.Direction.ASC, "id"));
  }

  private String slug(String title) {
    String normalized =
        Normalizer.normalize(title, Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "")
            .toLowerCase(Locale.ROOT);
    String slug = INVALID_SLUG_CHARACTERS.matcher(normalized).replaceAll("-");
    slug = slug.replaceAll("(^-)|(-$)", "");
    if (slug.isBlank()) {
      return "formulario";
    }
    return slug.length() > 80 ? slug.substring(0, 80).replaceAll("-$", "") : slug;
  }

  private static final class Codigos {
    private final Map<Long, String> porEstudante = new HashMap<>();
    private final Set<String> usados = new HashSet<>();

    String de(Long estudanteId) {
      return porEstudante.computeIfAbsent(estudanteId, ignored -> novo());
    }

    private String novo() {
      String codigo;
      do {
        codigo = "E" + String.format("%010x", ALEATORIO.nextLong() & 0xFF_FFFF_FFFFL);
      } while (!usados.add(codigo));
      return codigo;
    }
  }

  @FunctionalInterface
  private interface PageFinder<T> {
    Page<T> find(Pageable pageable);
  }

  @FunctionalInterface
  private interface RowWriter<T> {
    void write(T item) throws IOException;
  }
}
