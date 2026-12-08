package com.example.demo.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;

/**
 * Le client choisit un bien. utilisateurId = le client (role CLIENT, pièce vérifiée).
 * Valeurs par défaut : loyerMensuel = prix du bien, caution = 0, avanceMois = 2.
 */
public record LocationRequest(
        @NotNull(message = "Le client est obligatoire") Long utilisateurId,
        @NotNull(message = "Le bien est obligatoire") Long bienId,
        @NotNull(message = "La date de début est obligatoire") LocalDate dateDebut,
        @NotNull(message = "La date de fin est obligatoire") LocalDate dateFin,
        @Positive(message = "Le loyer mensuel doit être positif") Double loyerMensuel,
        @PositiveOrZero(message = "La caution ne peut pas être négative") Double caution,
        @PositiveOrZero(message = "L'avance (en mois) ne peut pas être négative") Integer avanceMois) {
}
