package com.example.demo.dto;

import com.example.demo.enums.StatutBien;
import com.example.demo.enums.TypeBien;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Création / modification d'un bien.
 * utilisateurId = le propriétaire du bien (role PROPRIETAIRE avec pièce vérifiée, ou ADMIN).
 * statutBien : seuls DISPONIBLE et MAINTENANCE sont acceptés (RESERVE et LOUE sont gérés par les locations).
 */
public record BienRequest(
        @NotNull(message = "L'utilisateur (propriétaire) est obligatoire") Long utilisateurId,
        @NotBlank(message = "Le titre est obligatoire") @Size(max = 255) String titre,
        String description,
        @Size(max = 100) String ville,
        @Size(max = 100) String quartier,
        @NotBlank(message = "L'adresse est obligatoire") @Size(max = 255) String adresse,
        @NotNull(message = "Le type de bien est obligatoire") TypeBien type,
        @Min(value = 1, message = "Le nombre de pièces doit être au moins 1") Integer nbrpiece,
        @Positive(message = "La surface doit être positive") Double surface,
        @NotNull(message = "Le prix (loyer mensuel) est obligatoire")
        @Positive(message = "Le prix doit être positif") Integer prix,
        @Size(max = 255) String image,
        StatutBien statutBien) {
}
