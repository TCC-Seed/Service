package com.tccseed.tcc_seed.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Getter
public class CampoInvalidoException extends ResponseStatusException {

  private final String campo;

  public CampoInvalidoException(HttpStatus status, String campo, String mensagem) {
    super(status, mensagem);
    this.campo = campo;
  }
}
