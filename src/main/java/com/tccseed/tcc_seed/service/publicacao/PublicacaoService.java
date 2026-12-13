package com.tccseed.tcc_seed.service.publicacao;

import com.tccseed.tcc_seed.controller.publicacao.dto.ImagemPublicacaoResponse;
import com.tccseed.tcc_seed.controller.publicacao.dto.PublicacaoAtualizacaoRequest;
import com.tccseed.tcc_seed.controller.publicacao.dto.PublicacaoRequest;
import com.tccseed.tcc_seed.controller.publicacao.dto.PublicacaoResponse;
import com.tccseed.tcc_seed.domain.entity.Funcionario;
import com.tccseed.tcc_seed.domain.entity.ImagemPublicacao;
import com.tccseed.tcc_seed.domain.entity.Publicacao;
import com.tccseed.tcc_seed.repository.EstudanteRepository;
import com.tccseed.tcc_seed.repository.FuncionarioRepository;
import com.tccseed.tcc_seed.repository.ImagemPublicacaoRepository;
import com.tccseed.tcc_seed.repository.ImagemPublicacaoVersaoProjection;
import com.tccseed.tcc_seed.repository.PublicacaoRepository;
import com.tccseed.tcc_seed.service.auditoria.AuditoriaService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional
public class PublicacaoService {
  static final int TAMANHO_MAXIMO_DA_IMAGEM = 2 * 1024 * 1024;
  private static final byte[] ASSINATURA_JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
  private static final byte[] ASSINATURA_PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

  private final PublicacaoRepository publicacaoRepository;
  private final FuncionarioRepository funcionarioRepository;
  private final EstudanteRepository estudanteRepository;
  private final AuditoriaService auditoriaService;
  private final ImagemPublicacaoRepository imagemPublicacaoRepository;

  public PublicacaoResponse criar(PublicacaoRequest request, UUID token, String role) {
    if (!"ROLE_FUNCIONARIO".equals(role)) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN, "A criação de publicações exige a role ROLE_FUNCIONARIO.");
    }

    Funcionario funcionarioAutenticado = funcionarioAutenticado(token);
    auditoriaService.identificarUsuario(funcionarioAutenticado);
    Publicacao publicacao = new Publicacao();
    preencher(
        publicacao,
        request.titulo(),
        request.descricao(),
        request.dataPublicacao(),
        request.categorias());
    publicacao.setFuncionario(funcionarioAutenticado);
    return PublicacaoResponse.from(publicacaoRepository.save(publicacao), null);
  }

  @Transactional(readOnly = true)
  public List<PublicacaoResponse> listar(UUID token, String categoria) {
    Long iesId = iesDoUsuario(token);
    List<Publicacao> publicacoes =
        publicacaoRepository.findVisiveisPorIesECategoria(iesId, categoria);
    Map<Long, Long> versoes = versoesDasImagens(publicacoes);
    return publicacoes.stream()
        .map(publicacao -> PublicacaoResponse.from(publicacao, versoes.get(publicacao.getId())))
        .toList();
  }

  @Transactional(readOnly = true)
  public PublicacaoResponse buscarPorId(Long id, UUID token) {
    Long iesId = iesDoUsuario(token);
    Publicacao publicacao =
        publicacaoRepository
            .findVisivelPorIdEIes(id, iesId)
            .orElseThrow(PublicacaoService::publicacaoNaoEncontrada);
    return comVersaoDaImagem(publicacao);
  }

  public PublicacaoResponse atualizar(Long id, PublicacaoAtualizacaoRequest request, UUID token) {
    Funcionario funcionarioAutenticado = funcionarioAutenticado(token);
    Publicacao publicacao = buscarParaAlteracao(id);
    validarMesmaIes(funcionarioAutenticado, publicacao);
    auditoriaService.identificarUsuario(funcionarioAutenticado);
    preencher(
        publicacao,
        request.titulo(),
        request.descricao(),
        request.dataPublicacao(),
        request.categorias());
    return comVersaoDaImagem(publicacaoRepository.save(publicacao));
  }

  public void excluir(Long id, UUID token) {
    Funcionario funcionarioAutenticado = funcionarioAutenticado(token);
    Publicacao publicacao = buscarParaAlteracao(id);
    validarMesmaIes(funcionarioAutenticado, publicacao);
    auditoriaService.identificarUsuario(funcionarioAutenticado);
    publicacaoRepository.delete(publicacao);
  }

  public void salvarImagem(Long id, String tipo, byte[] conteudo, UUID token) {
    Funcionario funcionarioAutenticado = funcionarioAutenticado(token);
    Publicacao publicacao = buscarParaAlteracao(id);
    validarMesmaIes(funcionarioAutenticado, publicacao);
    validarImagem(tipo, conteudo);
    ImagemPublicacao imagem =
        imagemPublicacaoRepository.findById(id).orElseGet(ImagemPublicacao::new);
    imagem.setIdPublicacao(id);
    imagem.setTipo(tipo);
    imagem.setConteudo(conteudo);
    imagem.setAtualizadaEm(Instant.now());
    imagemPublicacaoRepository.save(imagem);
  }

  public void excluirImagem(Long id, UUID token) {
    Funcionario funcionarioAutenticado = funcionarioAutenticado(token);
    Publicacao publicacao = buscarParaAlteracao(id);
    validarMesmaIes(funcionarioAutenticado, publicacao);
    if (imagemPublicacaoRepository.findById(id).isPresent()) {
      imagemPublicacaoRepository.deleteById(id);
    }
  }

  @Transactional(readOnly = true)
  public ImagemPublicacaoResponse buscarImagem(Long id, UUID token) {
    Long iesId = iesDoUsuario(token);
    publicacaoRepository
        .findVisivelPorIdEIes(id, iesId)
        .orElseThrow(PublicacaoService::publicacaoNaoEncontrada);
    ImagemPublicacao imagem =
        imagemPublicacaoRepository
            .findById(id)
            .orElseThrow(
                () ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "A publicação não tem imagem."));
    return new ImagemPublicacaoResponse(imagem.getTipo(), imagem.getConteudo());
  }

  private static void validarImagem(String tipo, byte[] conteudo) {
    if (conteudo == null || conteudo.length == 0) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A imagem está vazia.");
    }
    if (conteudo.length > TAMANHO_MAXIMO_DA_IMAGEM) {
      throw new ResponseStatusException(
          HttpStatus.CONTENT_TOO_LARGE, "A imagem pode ter no máximo 2 MB.");
    }
    if (!assinaturaConfere(tipo, conteudo)) {
      throw new ResponseStatusException(
          HttpStatus.UNSUPPORTED_MEDIA_TYPE, "A imagem precisa ser JPEG, PNG ou WebP.");
    }
  }

  private static boolean assinaturaConfere(String tipo, byte[] conteudo) {
    return switch (tipo) {
      case "image/jpeg" -> comecaCom(conteudo, ASSINATURA_JPEG, 0);
      case "image/png" -> comecaCom(conteudo, ASSINATURA_PNG, 0);
      case "image/webp" ->
          comecaCom(conteudo, "RIFF".getBytes(StandardCharsets.US_ASCII), 0)
              && comecaCom(conteudo, "WEBP".getBytes(StandardCharsets.US_ASCII), 8);
      default -> false;
    };
  }

  private static boolean comecaCom(byte[] conteudo, byte[] assinatura, int posicao) {
    return conteudo.length >= posicao + assinatura.length
        && Arrays.equals(
            conteudo, posicao, posicao + assinatura.length, assinatura, 0, assinatura.length);
  }

  private PublicacaoResponse comVersaoDaImagem(Publicacao publicacao) {
    return PublicacaoResponse.from(
        publicacao, versoesDasImagens(List.of(publicacao)).get(publicacao.getId()));
  }

  private Map<Long, Long> versoesDasImagens(List<Publicacao> publicacoes) {
    if (publicacoes.isEmpty()) {
      return Map.of();
    }
    List<Long> ids = publicacoes.stream().map(Publicacao::getId).toList();
    return imagemPublicacaoRepository.findVersoesPorPublicacoes(ids).stream()
        .collect(
            Collectors.toMap(
                ImagemPublicacaoVersaoProjection::getIdPublicacao,
                versao -> versao.getAtualizadaEm().toEpochMilli()));
  }

  private void preencher(
      Publicacao publicacao,
      String titulo,
      String descricao,
      LocalDate dataPublicacao,
      List<String> categoriasRecebidas) {
    publicacao.setTitulo(titulo);
    publicacao.setDescricao(descricao);
    publicacao.setDataPublicacao(dataPublicacao);
    if (categoriasRecebidas == null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "A lista de categorias é obrigatória.");
    }
    Set<String> categorias = new LinkedHashSet<>();
    for (String categoria : categoriasRecebidas) {
      if (categoria == null || categoria.isBlank()) {
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "As categorias não podem ser vazias.");
      }
      categorias.add(categoria.trim());
    }
    publicacao.setCategorias(categorias);
  }

  private Long iesDoUsuario(UUID token) {
    return funcionarioRepository
        .findIesIdByToken(token)
        .or(() -> estudanteRepository.findIesIdByToken(token))
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
  }

  private Funcionario funcionarioAutenticado(UUID token) {
    return funcionarioRepository
        .findByToken(token)
        .orElseThrow(
            () ->
                new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "A operação exige um funcionário autenticado."));
  }

  private Publicacao buscarParaAlteracao(Long id) {
    return publicacaoRepository
        .findComFuncionarioECategoriasPorId(id)
        .orElseThrow(PublicacaoService::publicacaoNaoEncontrada);
  }

  private void validarMesmaIes(Funcionario funcionario, Publicacao publicacao) {
    if (!funcionario.getIes().getId().equals(publicacao.getFuncionario().getIes().getId())) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN, "A operação exige um funcionário da mesma IES da publicação.");
    }
  }

  private static ResponseStatusException publicacaoNaoEncontrada() {
    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Publicação não encontrada.");
  }
}
