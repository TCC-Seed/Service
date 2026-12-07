package com.tccseed.tcc_seed.controller.formulariobase.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class FormularioBaseRequestTest {
  private static Validator validator;
  private static jakarta.validation.ValidatorFactory validatorFactory;

  @BeforeAll
  static void setUpValidator() {
    validatorFactory = Validation.buildDefaultValidatorFactory();
    validator = validatorFactory.getValidator();
  }

  @AfterAll
  static void closeValidator() {
    validatorFactory.close();
  }

  @Test
  void aceitaNotasNosLimitesDaEscala() {
    assertTrue(validator.validate(request(1)).isEmpty());
    assertTrue(validator.validate(request(5)).isEmpty());
  }

  @Test
  void rejeitaNotasForaDaEscalaMasAceitaNulas() {
    assertFalse(validator.validate(request(0)).isEmpty());
    assertFalse(validator.validate(request(6)).isEmpty());
    assertTrue(validator.validate(request(null)).isEmpty());
  }

  private FormularioBaseRequest request(Integer nota) {
    return new FormularioBaseRequest(
        nota, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, null, null);
  }
}
