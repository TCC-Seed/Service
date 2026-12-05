package com.tccseed.tcc_seed.controller.auth.dto;

import com.tccseed.tcc_seed.domain.enums.TipoUsuario;
import io.swagger.v3.oas.annotations.media.Schema;

public record FuncionarioCadastroResponse(
    @Schema(
            description = "Sempre retornado. Identificador do usuário cadastrado.",
            requiredMode = Schema.RequiredMode.REQUIRED,
            accessMode = Schema.AccessMode.READ_ONLY,
            example = "42")
        Long id,
    @Schema(
            description = "Sempre retornado. E-mail do cadastro; não é usado para login.",
            requiredMode = Schema.RequiredMode.REQUIRED,
            accessMode = Schema.AccessMode.READ_ONLY,
            example = "ana.silva@example.com")
        String email,
    @Schema(
            description = "Sempre retornado. Nome de usuário único usado para login.",
            requiredMode = Schema.RequiredMode.REQUIRED,
            accessMode = Schema.AccessMode.READ_ONLY,
            example = "ana.silva")
        String username,
    @Schema(
            description = "Sempre retornado. Tipo do usuário: FUNCIONARIO.",
            requiredMode = Schema.RequiredMode.REQUIRED,
            accessMode = Schema.AccessMode.READ_ONLY,
            example = "FUNCIONARIO")
        TipoUsuario tipo,
    @Schema(
            description =
                "Presente só quando o cadastro criou a IES (novaIes): a chave de vínculo para os"
                    + " colegas entrarem como funcionários. Nulo ao entrar numa IES existente.",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED,
            accessMode = Schema.AccessMode.READ_ONLY,
            nullable = true,
            example = "exemplo_de_chave_privada_compartilhada_da_ies")
        String chaveIes) {}
