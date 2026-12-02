package com.example.demo.exception;

/** Demande incohérente (HTTP 400), par exemple une date de fin avant la date de début. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
