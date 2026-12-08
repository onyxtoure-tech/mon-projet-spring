package com.example.demo.dto;

import com.example.demo.entity.Contrat;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ContratResponse(
        Long id,
        String referenceContrat,
        String typeContrat,
        LocalDate dateContrat,
        Integer echeanceMois,
        String document,
        boolean signeUtilisateur,
        Long locationId,
        Long bienId,
        UtilisateurResume client,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static ContratResponse from(Contrat c, Long locationId) {
        return new ContratResponse(
                c.getId(), c.getReferenceContrat(), c.getTypeContrat(), c.getDateContrat(), c.getEcheanceMois(),
                c.getDocument(), c.isSigneUtilisateur(), locationId, c.getBien().getId(),
                UtilisateurResume.from(c.getUtilisateur()), c.getCreatedAt(), c.getUpdatedAt());
    }
}
