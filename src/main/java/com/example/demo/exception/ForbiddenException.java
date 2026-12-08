package com.example.demo.exception;

/** Le rôle de l'utilisateur ne permet pas cette action (HTTP 403). */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
