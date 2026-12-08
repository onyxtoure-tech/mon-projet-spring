package com.example.demo.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Création du contrat d'une location. Tous les champs sont facultatifs :
 * dateContrat = aujourd'hui, echeanceMois = durée de la location en mois.
 */
public record ContratRequest(
        @Size(max = 100) String typeContrat,
        LocalDate dateContrat,
        @Min(value = 1, message = "La durée doit être d'au moins 1 mois") Integer echeanceMois,
        @Size(max = 255) String document) {
}
