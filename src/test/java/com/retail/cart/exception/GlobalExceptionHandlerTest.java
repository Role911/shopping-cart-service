package com.retail.cart.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler exceptionHandler = new GlobalExceptionHandler();

    @Test
    void duplicateKeyDuringConcurrentCartCreationReturnsConflict() {
        ProblemDetail problem = exceptionHandler.handleDuplicateKey(
                new DuplicateKeyException("Duplicate customerId")
        );

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problem.getDetail())
                .isEqualTo("A cart for this customer was created concurrently. Please retry.");
    }
}