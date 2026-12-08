package com.example.demo.dto;

import com.example.demo.entity.Utilisateur;
import com.example.demo.enums.Role;
import com.example.demo.enums.TypePiece;

import java.time.LocalDateTime;

/** Utilisateur renvoyé par l'API : jamais de mot de passe. */
public record UtilisateurResponse(
        Long id,
        String nom,
        String prenom,
        String email,
        String tel,
        Role role,
        String adresse,
        TypePiece typePiece,
        String numeroPiece,
        String documentRecto,
        String documentVerso,
        boolean pieceVerifiee,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static UtilisateurResponse from(Utilisateur u) {
        return new UtilisateurResponse(
                u.getId(), u.getNom(), u.getPrenom(), u.getEmail(), u.getTel(), u.getRole(),
                u.getAdresse(), u.getTypePiece(), u.getNumeroPiece(), u.getDocumentRecto(), u.getDocumentVerso(),
                u.isPieceVerifiee(), u.getCreatedAt(), u.getUpdatedAt());
    }
}
