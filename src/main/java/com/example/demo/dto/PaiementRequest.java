package com.example.demo.dto;

import com.example.demo.enums.ModePaiement;
import com.example.demo.enums.TypePaiement;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

/**
 * Enregistrement d'un paiement. utilisateurId = celui qui enregistre : le client de la location,
 * le propriétaire du bien, ou un ADMIN. numeroEcheance est obligatoire pour un paiement de type LOYER.
 */
public record PaiementRequest(
        @NotNull(message = "L'utilisateur est obligatoire") Long utilisateurId,
        @NotNull(message = "Le type de paiement est obligatoire (CAUTION, AVANCE ou LOYER)") TypePaiement typePaiement,
        @Min(value = 1, message = "Le numéro d'échéance commence à 1") Integer numeroEcheance,
        LocalDate datePaiement,
        @NotNull(message = "Le montant est obligatoire")
        @Positive(message = "Le montant doit être positif") Double montantVerse,
        @NotNull(message = "Le mode de paiement est obligatoire") ModePaiement modePaiement) {
}
