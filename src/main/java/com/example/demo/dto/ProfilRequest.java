package com.example.demo.dto;

import com.example.demo.enums.TypePiece;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Modification du profil. Changer le type, le numéro, le recto ou le verso de la pièce
 * remet la vérification à zéro (l'ADMIN doit revérifier).
 */
public record ProfilRequest(
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 255) String nom,
        @NotBlank(message = "Le prénom est obligatoire") @Size(max = 255) String prenom,
        @NotBlank(message = "Le téléphone est obligatoire") @Size(max = 50) String tel,
        @Size(max = 255) String adresse,
        TypePiece typePiece,
        @Size(max = 100) String numeroPiece,
        @Size(max = 255) String documentRecto,
        @Size(max = 255) String documentVerso) {
}
