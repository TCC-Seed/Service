package com.tccseed.tcc_seed.controller.formulariobase.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FormularioBaseRequest(
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoAutoconhecimento,
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoHidratacao,
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoExercicios,
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoAlimentacao,
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoAcademia,
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoMental,
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoTrabalho,
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoSocial,
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoSono,
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoLazer,
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoCultura,
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoFinanceiro,
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoAmoroso,
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoAcess,
    @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3", nullable = true)
        Integer secaoBemEstar,
    @Size(max = 5000, message = "A anotação deve ter no máximo 5000 caracteres.")
        @Schema(description = "Anotação opcional", maxLength = 5000)
        String anotacao,
    @Schema(
            description =
                "Dia em que o estudante preencheu; hoje ou ontem no horário de Brasília. Ignorado na atualização.",
            example = "2026-12-07")
        LocalDate dataPreenchimento) {}
