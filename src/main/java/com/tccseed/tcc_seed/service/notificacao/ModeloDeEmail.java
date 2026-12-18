package com.tccseed.tcc_seed.service.notificacao;

import java.util.List;
import java.util.Locale;

public record ModeloDeEmail(
    String assunto,
    String sobrescrito,
    String titulo,
    List<String> paragrafos,
    String rotuloDoBotao,
    String linkDoBotao,
    String rodape) {
  public ModeloDeEmail {
    paragrafos = List.copyOf(paragrafos);
  }

  public String texto(String nomeAplicacao) {
    StringBuilder texto = new StringBuilder();
    if (sobrescrito != null) {
      texto.append(sobrescrito).append("\n\n");
    }
    texto.append(titulo).append("\n\n");
    paragrafos.forEach(paragrafo -> texto.append(paragrafo).append("\n\n"));
    texto.append(rotuloDoBotao).append(": ").append(linkDoBotao).append("\n\n");
    texto.append(rodape).append("\n\n").append(nomeAplicacao);
    return texto.toString();
  }

  public String html(String nomeAplicacao) {
    String nome = escapar(nomeAplicacao);
    StringBuilder html = new StringBuilder();
    html.append(
            "<html><body style=\"margin:0;padding:32px 16px;background-color:#f6fbf9;"
                + "font-family:Arial,sans-serif;color:#171717;line-height:1.6\">"
                + "<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\""
                + " style=\"max-width:600px;margin:0 auto;background:#ffffff;border:1px solid #dce9e3;"
                + "border-radius:12px;border-top:6px solid #73c9a8\"><tr><td style=\"padding:28px 32px 32px\">"
                + "<p style=\"margin:0 0 24px;text-align:center;font-family:Georgia,serif;font-size:27px;"
                + "letter-spacing:3px;color:#173d30\">")
        .append(nome.toUpperCase(Locale.ROOT))
        .append("</p>");
    if (sobrescrito != null) {
      html.append("<p style=\"margin:0 0 12px;font-size:14px;color:#315d4b\">")
          .append(escapar(sobrescrito))
          .append("</p>");
    }
    html.append("<h1 style=\"margin:0 0 18px;font-size:24px;line-height:1.3;color:#171717\">")
        .append(escapar(titulo))
        .append("</h1>");
    for (String paragrafo : paragrafos) {
      html.append("<p style=\"margin:0 0 16px;font-size:15px\">")
          .append(escapar(paragrafo).replace("\n", "<br>"))
          .append("</p>");
    }
    html.append("<p style=\"margin:8px 0 24px\"><a href=\"")
        .append(escapar(linkDoBotao))
        .append(
            "\" style=\"display:inline-block;padding:13px 24px;background:#73c9a8;color:#102d23;"
                + "text-decoration:none;font-size:16px;font-weight:bold;border-radius:24px\">")
        .append(escapar(rotuloDoBotao))
        .append(
            "</a></p><hr style=\"border:0;border-top:1px solid #dce9e3;margin:0 0 14px\">"
                + "<p style=\"margin:0;font-size:14px;color:#555\">")
        .append(escapar(rodape))
        .append(
            "</p><p style=\"margin:12px 0 0;font-family:Georgia,serif;font-size:15px;"
                + "letter-spacing:1px;color:#315d4b\">")
        .append(nome)
        .append("</p></td></tr></table></body></html>");
    return html.toString();
  }

  private static String escapar(String valor) {
    return valor
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;");
  }
}
