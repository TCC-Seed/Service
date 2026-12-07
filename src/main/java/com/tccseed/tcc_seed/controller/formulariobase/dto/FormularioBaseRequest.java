package com.tccseed.tcc_seed.controller.formulariobase.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FormularioBaseRequest(
    @NotNull @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3")
        Integer secaoAutoconhecimento,
    @NotNull @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3")
        Integer secaoHidratacao,
    @NotNull @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3")
        Integer secaoExercicios,
    @NotNull @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3")
        Integer secaoAlimentacao,
    @NotNull @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3")
        Integer secaoAcademia,
    @NotNull @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3")
        Integer secaoMental,
    @NotNull @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3")
        Integer secaoTrabalho,
    @NotNull @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3")
        Integer secaoSocial,
    @NotNull @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3") Integer secaoSono,
    @NotNull @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3")
        Integer secaoLazer,
    @NotNull @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3")
        Integer secaoCultura,
    @NotNull @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3")
        Integer secaoFinanceiro,
    @NotNull @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3")
        Integer secaoAmoroso,
    @NotNull @Min(1) @Max(5) @Schema(minimum = "1", maximum = "5", example = "3")
        Integer secaoAcess,
    @Size(max = 5000, message = "A anotação deve ter no máximo 5000 caracteres.")
        @Schema(description = "Anotação opcional", maxLength = 5000)
        String anotacao,
    @Schema(
            description =
                "Dia em que o estudante preencheu; hoje ou ontem no horário de Brasília. Ignorado na atualização.",
            example = "2026-12-07")
        LocalDate dataPreenchimento) {}
