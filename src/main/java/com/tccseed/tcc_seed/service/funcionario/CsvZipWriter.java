package com.tccseed.tcc_seed.service.funcionario;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

final class CsvZipWriter {
  private static final byte[] BOM = {(byte) 0xef, (byte) 0xbb, (byte) 0xbf};

  private final ZipOutputStream zip;

  CsvZipWriter(ZipOutputStream zip) {
    this.zip = zip;
  }

  void start(String path, List<String> headers) throws IOException {
    zip.putNextEntry(new ZipEntry(path));
    zip.write(BOM);
    row((Object[]) headers.toArray(String[]::new));
  }

  void row(Object... values) throws IOException {
    StringBuilder line = new StringBuilder();
    for (int index = 0; index < values.length; index++) {
      if (index > 0) {
        line.append(',');
      }
      Object value = values[index];
      String text = value == null ? "" : value.toString();
      if (value instanceof String) {
        text = protectFormula(text);
      }
      line.append('"').append(text.replace("\"", "\"\"")).append('"');
    }
    line.append("\r\n");
    zip.write(line.toString().getBytes(StandardCharsets.UTF_8));
  }

  void end() throws IOException {
    zip.closeEntry();
  }

  private String protectFormula(String value) {
    if (!value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0) {
      return "'" + value;
    }
    return value;
  }
}
