package com.example.demo.dto;

import com.example.demo.enums.TypePiece;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Création d'un PROPRIETAIRE par un ADMIN (administrateurId = l'ADMIN qui agit).
 * Le compte naît avec pieceVerifiee = false : l'ADMIN doit ensuite vérifier la pièce (recto + verso)
 * avant de pouvoir lui attribuer des biens.
 */
public record ProprietaireRequest(
        @NotNull(message = "L'administrateur est obligatoire") Long administrateurId,
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 255) String nom,
        @NotBlank(message = "Le prénom est obligatoire") @Size(max = 255) String prenom,
        @NotBlank(message = "L'email est obligatoire") @Email(message = "L'email n'est pas valide") @Size(max = 255) String email,
        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caractères") String motDePasse,
        @NotBlank(message = "Le téléphone est obligatoire") @Size(max = 50) String tel,
        @Size(max = 255) String adresse,
        TypePiece typePiece,
        @Size(max = 100) String numeroPiece,
        @Size(max = 255) String documentRecto,
        @Size(max = 255) String documentVerso) {
}
