package com.example.demo.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

/**
 * Format unique des erreurs renvoyées au front-end.
 * {@code errors} n'apparaît que pour les erreurs de validation (champ -> message).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(Instant timestamp, int status, String message, Map<String, String> errors) {
}
