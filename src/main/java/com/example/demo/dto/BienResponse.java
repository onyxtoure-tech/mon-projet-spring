package com.example.demo.dto;

import com.example.demo.entity.Bien;
import com.example.demo.enums.StatutBien;
import com.example.demo.enums.TypeBien;

import java.time.LocalDateTime;

public record BienResponse(
        Long id,
        String titre,
        String description,
        String ville,
        String quartier,
        String adresse,
        TypeBien type,
        Integer nbrpiece,
        Double surface,
        Integer prix,
        StatutBien statutBien,
        String image,
        UtilisateurResume proprietaire,
        UtilisateurResume administrateur,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static BienResponse from(Bien b) {
        return new BienResponse(
                b.getId(), b.getTitre(), b.getDescription(), b.getVille(), b.getQuartier(), b.getAdresse(),
                b.getType(), b.getNbrpiece(), b.getSurface(), b.getPrix(), b.getStatutBien(), b.getImage(),
                UtilisateurResume.from(b.getUtilisateur()), UtilisateurResume.from(b.getAdministrateur()),
                b.getCreatedAt(), b.getUpdatedAt());
    }
}
