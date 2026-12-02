package com.example.demo.dto;

import com.example.demo.entity.Location;
import com.example.demo.enums.StatutLocation;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record LocationResponse(
        Long id,
        BienResponse bien,
        UtilisateurResume client,
        LocalDate dateDebut,
        LocalDate dateFin,
        Double loyerMensuel,
        Double caution,
        Integer avanceMois,
        StatutLocation statutLocation,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static LocationResponse from(Location l) {
        return new LocationResponse(
                l.getId(), BienResponse.from(l.getBien()), UtilisateurResume.from(l.getUtilisateur()),
                l.getDateDebut(), l.getDateFin(), l.getLoyerMensuel(), l.getCaution(), l.getAvanceMois(),
                l.getStatutLocation(), l.getCreatedAt(), l.getUpdatedAt());
    }
}
