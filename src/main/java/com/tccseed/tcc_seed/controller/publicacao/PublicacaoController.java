package com.tccseed.tcc_seed.controller.publicacao;

import com.tccseed.tcc_seed.controller.publicacao.dto.ImagemPublicacaoResponse;
import com.tccseed.tcc_seed.controller.publicacao.dto.PublicacaoAtualizacaoRequest;
import com.tccseed.tcc_seed.controller.publicacao.dto.PublicacaoRequest;
import com.tccseed.tcc_seed.controller.publicacao.dto.PublicacaoResponse;
import com.tccseed.tcc_seed.service.publicacao.PublicacaoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "publicacao-controller")
@RequestMapping("/publicacoes")
@RequiredArgsConstructor
public class PublicacaoController {
  private final PublicacaoService service;

  @PostMapping
  public ResponseEntity<PublicacaoResponse> criar(
      @Valid @RequestBody PublicacaoRequest request, Authentication auth) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(service.criar(request, token(auth), role(auth)));
  }

  @GetMapping
  public List<PublicacaoResponse> listar(
      @RequestParam(required = false) String categoria, Authentication auth) {
    return service.listar(token(auth), categoria);
  }

  @GetMapping("/{id}")
  public PublicacaoResponse buscarPorId(@PathVariable Long id, Authentication auth) {
    return service.buscarPorId(id, token(auth));
  }

  @PutMapping("/{id}")
  public PublicacaoResponse atualizar(
      @PathVariable Long id,
      @Valid @RequestBody PublicacaoAtualizacaoRequest request,
      Authentication auth) {
    return service.atualizar(id, request, token(auth));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> excluir(@PathVariable Long id, Authentication auth) {
    service.excluir(id, token(auth));
    return ResponseEntity.noContent().build();
  }

  @PutMapping(
      value = "/{id}/imagem",
      consumes = {MediaType.IMAGE_JPEG_VALUE, MediaType.IMAGE_PNG_VALUE, "image/webp"})
  public ResponseEntity<Void> salvarImagem(
      @PathVariable Long id,
      @RequestHeader(HttpHeaders.CONTENT_TYPE) MediaType tipo,
      @RequestBody byte[] conteudo,
      Authentication auth) {
    service.salvarImagem(id, tipo.getType() + "/" + tipo.getSubtype(), conteudo, token(auth));
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/{id}/imagem")
  public ResponseEntity<Void> excluirImagem(@PathVariable Long id, Authentication auth) {
    service.excluirImagem(id, token(auth));
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{id}/imagem")
  public ResponseEntity<byte[]> buscarImagem(@PathVariable Long id, Authentication auth) {
    ImagemPublicacaoResponse imagem = service.buscarImagem(id, token(auth));
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(imagem.tipo()))
        .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate())
        .header("X-Content-Type-Options", "nosniff")
        .body(imagem.conteudo());
  }

  private UUID token(Authentication authentication) {
    return UUID.fromString(authentication.getName());
  }

  private String role(Authentication authentication) {
    return authentication.getAuthorities().stream()
        .map(GrantedAuthority::getAuthority)
        .filter(authority -> authority.startsWith("ROLE_"))
        .findFirst()
        .orElse("");
  }
}
