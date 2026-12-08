package com.tccseed.tcc_seed.service.auth;

import java.time.LocalDateTime;

public record SenhaAlterada(String email, String nome, LocalDateTime quando) {}
