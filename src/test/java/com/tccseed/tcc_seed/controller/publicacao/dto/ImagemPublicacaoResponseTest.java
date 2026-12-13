package com.tccseed.tcc_seed.controller.publicacao.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class ImagemPublicacaoResponseTest {

  @Test
  void comparaPeloConteudoDosBytes() {
    ImagemPublicacaoResponse uma = new ImagemPublicacaoResponse("image/png", new byte[] {1, 2});
    ImagemPublicacaoResponse igual = new ImagemPublicacaoResponse("image/png", new byte[] {1, 2});

    assertEquals(uma, igual);
    assertEquals(uma.hashCode(), igual.hashCode());
    assertNotEquals(uma, new ImagemPublicacaoResponse("image/png", new byte[] {1, 3}));
    assertNotEquals(uma, new ImagemPublicacaoResponse("image/jpeg", new byte[] {1, 2}));
  }

  @Test
  void toStringMostraOTamanhoENaoOsBytes() {
    assertEquals(
        "ImagemPublicacaoResponse[tipo=image/png, bytes=2]",
        new ImagemPublicacaoResponse("image/png", new byte[] {1, 2}).toString());
  }
}
