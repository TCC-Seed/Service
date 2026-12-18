package com.tccseed.tcc_seed.service.notificacao;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ModeloDeEmailTest {

  private final ModeloDeEmail modelo =
      new ModeloDeEmail(
          "Assunto",
          "Evento da <IES>",
          "Roda & conversa",
          List.of("Linha 1\nLinha 2"),
          "Abrir",
          "https://app.example.test/a?b=1&c=2",
          "Rodapé");

  @Test
  void htmlEscapaOConteudoEQuebraAsLinhas() {
    String html = modelo.html("Seed");

    assertTrue(html.contains("SEED"));
    assertTrue(html.contains("Evento da &lt;IES&gt;"));
    assertTrue(html.contains("Roda &amp; conversa"));
    assertTrue(html.contains("Linha 1<br>Linha 2"));
    assertTrue(html.contains("https://app.example.test/a?b=1&amp;c=2"));
    assertFalse(html.contains("<IES>"));
  }

  @Test
  void textoTemTodasAsPartesEOLink() {
    String texto = modelo.texto("Seed");

    assertTrue(texto.startsWith("Evento da <IES>"));
    assertTrue(texto.contains("Roda & conversa"));
    assertTrue(texto.contains("Abrir: https://app.example.test/a?b=1&c=2"));
    assertTrue(texto.endsWith("Seed"));
  }

  @Test
  void semSobrescritoComecaPeloTitulo() {
    ModeloDeEmail semSobrescrito =
        new ModeloDeEmail("A", null, "Olá, Ana!", List.of("P"), "Ir", "https://x", "R");

    assertTrue(semSobrescrito.texto("Seed").startsWith("Olá, Ana!"));
    assertFalse(semSobrescrito.html("Seed").contains("null"));
  }
}
