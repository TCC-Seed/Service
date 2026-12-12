package com.tccseed.tcc_seed.service.funcionario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tccseed.tcc_seed.domain.entity.Estudante;
import com.tccseed.tcc_seed.domain.entity.FormularioBase;
import com.tccseed.tcc_seed.domain.entity.FormularioPersonalizado;
import com.tccseed.tcc_seed.domain.entity.Funcionario;
import com.tccseed.tcc_seed.domain.entity.ItemRespostaFormularioPersonalizado;
import com.tccseed.tcc_seed.domain.entity.PerguntaFormularioPersonalizado;
import com.tccseed.tcc_seed.domain.entity.RespostaFormularioPersonalizado;
import com.tccseed.tcc_seed.domain.entity.id.ItemRespostaFormularioPersonalizadoId;
import com.tccseed.tcc_seed.domain.enums.Genero;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.FormularioBaseRepository;
import com.tccseed.tcc_seed.repository.FormularioPerguntaRepository;
import com.tccseed.tcc_seed.repository.FormularioPersonalizadoRepository;
import com.tccseed.tcc_seed.repository.FuncionarioRepository;
import com.tccseed.tcc_seed.repository.ItemRespostaFormularioPersonalizadoRepository;
import com.tccseed.tcc_seed.repository.RespostaFormularioPersonalizadoRepository;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class ExportacaoFuncionarioServiceTest {
  private static final Long IES_DA_SESSAO = 7L;
  private static final Long OUTRA_IES = 8L;
  private static final UUID TOKEN = UUID.randomUUID();

  @Mock private EstudanteRepository estudantes;
  @Mock private FuncionarioRepository funcionarios;
  @Mock private FormularioBaseRepository formulariosBase;
  @Mock private FormularioPersonalizadoRepository formularios;
  @Mock private FormularioPerguntaRepository perguntasDoFormulario;
  @Mock private RespostaFormularioPersonalizadoRepository respostas;
  @Mock private ItemRespostaFormularioPersonalizadoRepository itens;

  private ExportacaoFuncionarioService service;

  @BeforeEach
  void preparar() {
    service =
        new ExportacaoFuncionarioService(
            estudantes,
            funcionarios,
            formulariosBase,
            formularios,
            perguntasDoFormulario,
            respostas,
            itens,
            Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneId.of("America/Sao_Paulo")));
  }

  @Test
  void exportaSomenteDadosDaIesDaSessaoComTodosOsCamposEProtecoesCsv() throws Exception {
    Estudante estudante = estudante(11L, "Ána, \"Silva\"\nLinha");
    Estudante estudanteDeOutraIes = estudante(12L, "Estudante IES Externa");
    Funcionario funcionario = funcionario(21L, "=SUM(A1:A2)");
    Funcionario funcionarioDeOutraIes = funcionario(22L, "Funcionário IES Externa");
    FormularioBase formularioBase = formularioBase(estudante);
    FormularioBase formularioBaseDeOutraIes = formularioBase(estudanteDeOutraIes);
    FormularioPersonalizado formulario = formulario(40L, "Saúde & bem-estar");
    FormularioPersonalizado formularioDeOutraIes = formulario(41L, "Formulário IES Externa");
    PerguntaFormularioPersonalizado perguntaUm = pergunta(51L, "Primeira pergunta");
    PerguntaFormularioPersonalizado perguntaDois = pergunta(52L, "Segunda pergunta");
    RespostaFormularioPersonalizado resposta = tentativa(formulario, estudante, 61L);
    RespostaFormularioPersonalizado tentativaIncompleta = tentativa(formulario, estudante, 62L);

    when(funcionarios.findIesIdByToken(TOKEN)).thenReturn(java.util.Optional.of(IES_DA_SESSAO));
    when(estudantes.findByIesId(any(), any()))
        .thenAnswer(
            invocation ->
                pagina(
                    invocation.<Long>getArgument(0).equals(IES_DA_SESSAO)
                        ? List.of(estudante)
                        : List.of(estudanteDeOutraIes)));
    when(funcionarios.findByIesId(any(), any()))
        .thenAnswer(
            invocation ->
                pagina(
                    invocation.<Long>getArgument(0).equals(IES_DA_SESSAO)
                        ? List.of(funcionario)
                        : List.of(funcionarioDeOutraIes)));
    when(formulariosBase.findAllByIesId(any(), any()))
        .thenAnswer(
            invocation ->
                pagina(
                    invocation.<Long>getArgument(0).equals(IES_DA_SESSAO)
                        ? List.of(formularioBase)
                        : List.of(formularioBaseDeOutraIes)));
    when(formularios.findAllByIesId(any(), any()))
        .thenAnswer(
            invocation ->
                pagina(
                    invocation.<Long>getArgument(0).equals(IES_DA_SESSAO)
                        ? List.of(formulario)
                        : List.of(formularioDeOutraIes)));
    when(perguntasDoFormulario.findPerguntasByFormularioId(40L))
        .thenReturn(List.of(perguntaUm, perguntaDois));
    when(perguntasDoFormulario.countByFormularioId(40L)).thenReturn(2L);
    when(respostas.findByFormularioAndIes(any(), any(), any()))
        .thenAnswer(
            invocation ->
                invocation.<Long>getArgument(1).equals(IES_DA_SESSAO)
                    ? pagina(List.of(resposta, tentativaIncompleta))
                    : pagina(List.of(tentativa(formularioDeOutraIes, estudanteDeOutraIes, 63L))));
    when(itens.findWithPerguntasByRespostaIds(List.of(61L, 62L)))
        .thenReturn(
            List.of(
                item(resposta, perguntaUm, "=HYPERLINK(\"x\")"),
                item(resposta, perguntaDois, "Texto, com \"aspas\"\ne nova linha"),
                item(tentativaIncompleta, perguntaUm, "Só uma resposta")));

    Map<String, String> arquivos = exportar();

    String codigo = codigoDoEstudante(arquivos);
    assertTrue(codigo.matches("E[0-9a-f]{10}"));
    assertEquals(
        "\ufeff\"codigo_estudante\",\"nascimento\",\"genero\",\"pais_origem\"\r\n"
            + "\""
            + codigo
            + "\",\"2000-01-02\",\"feminino\",\"Brasil\"\r\n",
        arquivos.get("estudantes.csv"));
    assertFalse(arquivos.values().stream().anyMatch(csv -> csv.contains("Silva")));
    assertFalse(arquivos.values().stream().anyMatch(csv -> csv.contains("M-11")));
    assertTrue(arquivos.get("funcionarios.csv").contains("\"'=SUM(A1:A2)\""));
    assertTrue(
        arquivos
            .get("funcionarios.csv")
            .startsWith("\ufeff\"id\",\"nome\",\"formacao\"\r\n"));
    assertTrue(
        arquivos
            .get("formularios_base/respostas.csv")
            .startsWith("\ufeff\"id\",\"codigo_estudante\",\"data_preenchimento\""));
    assertTrue(arquivos.get("formularios_base/respostas.csv").contains("\"" + codigo + "\""));
    assertFalse(arquivos.get("formularios_base/respostas.csv").contains(",\"11\","));
    assertTrue(arquivos.get("formularios_base/respostas.csv").contains("\"'=2+2\""));
    assertTrue(arquivos.get("formularios_base/respostas.csv").contains("secao_bem_estar"));
    assertTrue(arquivos.get("formularios_base/respostas.csv").contains(",\"5\","));
    assertTrue(
        arquivos
            .get("formularios_personalizados/40-saude-bem-estar/respostas.csv")
            .contains("\"61\",\"" + codigo + "\",\"2026-10-30\",\"true\""));
    assertTrue(
        arquivos
            .get("formularios_personalizados/40-saude-bem-estar/respostas.csv")
            .startsWith("\ufeff\"id\",\"codigo_estudante\","));
    assertTrue(
        arquivos
            .get("formularios_personalizados/40-saude-bem-estar/formulario.csv")
            .contains("\"40\",\"Saúde & bem-estar\",\"2\",\"nao_respondido\""));
    assertTrue(
        arquivos
            .get("formularios_personalizados/40-saude-bem-estar/perguntas.csv")
            .contains("\"40\",\"51\",\"Primeira pergunta\""));
    assertFalse(
        arquivos
            .get("formularios_personalizados/40-saude-bem-estar/respostas.csv")
            .contains("\"62\""));
    assertTrue(
        arquivos
            .get("formularios_personalizados/40-saude-bem-estar/itens_resposta.csv")
            .contains("\"61\",\"51\",\"'=HYPERLINK(\""));
    assertFalse(
        arquivos
            .get("formularios_personalizados/40-saude-bem-estar/itens_resposta.csv")
            .contains("\"62\""));
    assertFalse(arquivos.values().stream().anyMatch(csv -> csv.contains("IES Externa")));

    verify(estudantes, never()).findByIesId(eq(OUTRA_IES), any());
    verify(funcionarios, never()).findByIesId(eq(OUTRA_IES), any());
    verify(formulariosBase, never()).findAllByIesId(eq(OUTRA_IES), any());
    verify(formularios, never()).findAllByIesId(eq(OUTRA_IES), any());
    verify(respostas, never()).findByFormularioAndIes(any(), eq(OUTRA_IES), any());
  }

  @Test
  void iesSemDadosAindaGeraArquivosComCabecalho() throws Exception {
    FormularioPersonalizado formulario = formulario(90L, "Sem respostas");
    when(funcionarios.findIesIdByToken(TOKEN)).thenReturn(java.util.Optional.of(IES_DA_SESSAO));
    when(estudantes.findByIesId(eq(IES_DA_SESSAO), any())).thenReturn(pagina(List.of()));
    when(funcionarios.findByIesId(eq(IES_DA_SESSAO), any())).thenReturn(pagina(List.of()));
    when(formulariosBase.findAllByIesId(eq(IES_DA_SESSAO), any())).thenReturn(pagina(List.of()));
    when(formularios.findAllByIesId(eq(IES_DA_SESSAO), any()))
        .thenReturn(pagina(List.of(formulario)));
    when(perguntasDoFormulario.findPerguntasByFormularioId(90L)).thenReturn(List.of());
    when(respostas.findByFormularioAndIes(eq(90L), eq(IES_DA_SESSAO), any()))
        .thenReturn(pagina(List.of()));

    Map<String, String> arquivos = exportar();

    assertTrue(arquivos.get("estudantes.csv").endsWith("\r\n"));
    assertTrue(arquivos.get("funcionarios.csv").endsWith("\r\n"));
    assertTrue(arquivos.get("formularios_base/respostas.csv").endsWith("\r\n"));
    assertTrue(
        arquivos
            .get("formularios_personalizados/90-sem-respostas/respostas.csv")
            .endsWith("\r\n"));
    assertTrue(
        arquivos
            .get("formularios_personalizados/90-sem-respostas/itens_resposta.csv")
            .endsWith("\r\n"));
    assertTrue(
        arquivos
            .get("formularios_personalizados/90-sem-respostas/formulario.csv")
            .contains("\"90\",\"Sem respostas\",\"0\",\"nao_respondido\""));
    assertFalse(
        arquivos
            .get("formularios_personalizados/90-sem-respostas/respostas.csv")
            .contains("\"90\""));
  }

  @Test
  void cadaExportacaoGeraCodigosNovos() throws Exception {
    Estudante estudante = estudante(11L, "Ana");
    when(funcionarios.findIesIdByToken(TOKEN)).thenReturn(java.util.Optional.of(IES_DA_SESSAO));
    when(estudantes.findByIesId(eq(IES_DA_SESSAO), any()))
        .thenAnswer(invocation -> pagina(List.of(estudante)));
    when(funcionarios.findByIesId(eq(IES_DA_SESSAO), any()))
        .thenAnswer(invocation -> pagina(List.of()));
    when(formulariosBase.findAllByIesId(eq(IES_DA_SESSAO), any()))
        .thenAnswer(invocation -> pagina(List.of()));
    when(formularios.findAllByIesId(eq(IES_DA_SESSAO), any()))
        .thenAnswer(invocation -> pagina(List.of()));

    String primeiro = codigoDoEstudante(exportar());
    String segundo = codigoDoEstudante(exportar());

    assertFalse(primeiro.equals(segundo));
  }

  private String codigoDoEstudante(Map<String, String> arquivos) {
    String linha = arquivos.get("estudantes.csv").split("\r\n")[1];
    return linha.substring(1, linha.indexOf('"', 1));
  }

  private Map<String, String> exportar() throws Exception {
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    service.escreverZip(TOKEN.toString(), output);
    Map<String, String> arquivos = new HashMap<>();
    try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(output.toByteArray()))) {
      for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
        arquivos.put(
            entry.getName(),
            new String(zip.readAllBytes(), StandardCharsets.UTF_8));
      }
    }
    return arquivos;
  }

  private <T> PageImpl<T> pagina(List<T> conteudo) {
    return new PageImpl<>(conteudo, PageRequest.of(0, 500), conteudo.size());
  }

  private Estudante estudante(Long id, String nome) {
    Estudante estudante = new Estudante();
    estudante.setId(id);
    estudante.setNome(nome);
    estudante.setMatricula("M-" + id);
    estudante.setNascimento(LocalDate.of(2000, 1, 2));
    estudante.setGenero(Genero.FEMININO);
    estudante.setPaisOrigem("Brasil");
    return estudante;
  }

  private Funcionario funcionario(Long id, String nome) {
    Funcionario funcionario = new Funcionario();
    funcionario.setId(id);
    funcionario.setNome(nome);
    funcionario.setFormacao("Pedagogia");
    return funcionario;
  }

  private FormularioBase formularioBase(Estudante estudante) {
    FormularioBase formulario = new FormularioBase();
    formulario.setId(31L);
    formulario.setEstudante(estudante);
    formulario.setDataPreenchimento(LocalDate.of(2026, 10, 29));
    formulario.setAnotacao("=2+2");
    formulario.setSecaoAutoconhecimento(1);
    formulario.setSecaoHidratacao(2);
    formulario.setSecaoExercicios(3);
    formulario.setSecaoAlimentacao(4);
    formulario.setSecaoAcademia(5);
    formulario.setSecaoMental(1);
    formulario.setSecaoTrabalho(2);
    formulario.setSecaoSocial(3);
    formulario.setSecaoSono(4);
    formulario.setSecaoLazer(5);
    formulario.setSecaoCultura(1);
    formulario.setSecaoFinanceiro(2);
    formulario.setSecaoAmoroso(3);
    formulario.setSecaoAcess(4);
    formulario.setSecaoBemEstar(5);
    return formulario;
  }

  private FormularioPersonalizado formulario(Long id, String titulo) {
    FormularioPersonalizado formulario = new FormularioPersonalizado();
    formulario.setId(id);
    formulario.setTitulo(titulo);
    return formulario;
  }

  private PerguntaFormularioPersonalizado pergunta(Long id, String enunciado) {
    PerguntaFormularioPersonalizado pergunta = new PerguntaFormularioPersonalizado();
    pergunta.setId(id);
    pergunta.setEnunciado(enunciado);
    return pergunta;
  }

  private RespostaFormularioPersonalizado tentativa(
      FormularioPersonalizado formulario, Estudante estudante, Long id) {
    RespostaFormularioPersonalizado resposta = new RespostaFormularioPersonalizado();
    resposta.setId(id);
    resposta.setFormulario(formulario);
    resposta.setUsuario(estudante);
    resposta.setDataPreenchimento(LocalDate.of(2026, 10, 30));
    return resposta;
  }

  private ItemRespostaFormularioPersonalizado item(
      RespostaFormularioPersonalizado resposta,
      PerguntaFormularioPersonalizado pergunta,
      String texto) {
    ItemRespostaFormularioPersonalizado item = new ItemRespostaFormularioPersonalizado();
    ItemRespostaFormularioPersonalizadoId id = new ItemRespostaFormularioPersonalizadoId();
    id.setIdResposta(resposta.getId());
    id.setIdPergunta(pergunta.getId());
    item.setId(id);
    item.setRespostaFormulario(resposta);
    item.setPergunta(pergunta);
    item.setResposta(texto);
    return item;
  }
}
