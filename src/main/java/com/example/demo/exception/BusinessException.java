package com.example.demo.exception;

/** Règle de gestion non respectée, par exemple « bien déjà réservé » (HTTP 409). */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
