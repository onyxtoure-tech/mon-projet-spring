package com.example.demo.dto;

import com.example.demo.enums.Role;
import com.example.demo.enums.TypePiece;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Création de compte. Le rôle vaut CLIENT par défaut ; PROPRIETAIRE est accepté ;
 * ADMIN est refusé (les comptes ADMIN ne se créent pas par inscription).
 * Pour CLIENT et PROPRIETAIRE, le type et le numéro de pièce d'identité sont obligatoires.
 */
public record InscriptionRequest(
        @NotBlank(message = "Le nom est obligatoire") @Size(max = 255) String nom,
        @NotBlank(message = "Le prénom est obligatoire") @Size(max = 255) String prenom,
        @NotBlank(message = "L'email est obligatoire") @Email(message = "L'email n'est pas valide") @Size(max = 255) String email,
        @NotBlank(message = "Le mot de passe est obligatoire")
        @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caractères") String motDePasse,
        @NotBlank(message = "Le téléphone est obligatoire") @Size(max = 50) String tel,
        Role role,
        @Size(max = 255) String adresse,
        TypePiece typePiece,
        @Size(max = 100) String numeroPiece,
        @Size(max = 255) String documentIdentite) {
}
