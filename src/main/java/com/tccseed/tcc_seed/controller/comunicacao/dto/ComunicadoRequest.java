package com.tccseed.tcc_seed.controller.comunicacao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ComunicadoRequest(
    @NotBlank
        @Size(max = 200)
        @Pattern(regexp = "[^\\r\\n]*", message = "O assunto não pode conter quebras de linha.")
        String assunto,
    @NotBlank @Size(max = 10_000) String corpo) {}
