package com.example.demo.dto;

import com.example.demo.entity.Paiement;
import com.example.demo.enums.ModePaiement;
import com.example.demo.enums.StatutPaiement;
import com.example.demo.enums.TypePaiement;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record PaiementResponse(
        Long id,
        Long locationId,
        UtilisateurResume utilisateur,
        Integer numeroEcheance,
        LocalDate datePaiement,
        Double montantVerse,
        ModePaiement modePaiement,
        TypePaiement typePaiement,
        StatutPaiement statut,
        String referenceRecu,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static PaiementResponse from(Paiement p) {
        return new PaiementResponse(
                p.getId(), p.getLocation().getId(), UtilisateurResume.from(p.getUtilisateur()),
                p.getNumeroEcheance(), p.getDatePaiement(), p.getMontantVerse(), p.getModePaiement(),
                p.getTypePaiement(), p.getStatut(), p.getReferenceRecu(), p.getCreatedAt(), p.getUpdatedAt());
    }
}
