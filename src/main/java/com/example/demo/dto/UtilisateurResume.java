package com.example.demo.dto;

import com.example.demo.entity.Utilisateur;

/** Identité minimale d'un utilisateur, affichée dans les biens, locations et paiements. */
public record UtilisateurResume(Long id, String nom, String prenom) {

    public static UtilisateurResume from(Utilisateur u) {
        return new UtilisateurResume(u.getId(), u.getNom(), u.getPrenom());
    }
}
