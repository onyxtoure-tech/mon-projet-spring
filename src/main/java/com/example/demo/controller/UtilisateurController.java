package com.example.demo.controller;

import com.example.demo.dto.ProfilRequest;
import com.example.demo.dto.UtilisateurResponse;
import com.example.demo.enums.Role;
import com.example.demo.service.UtilisateurService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/utilisateurs")
public class UtilisateurController {

    private final UtilisateurService utilisateurService;

    public UtilisateurController(UtilisateurService utilisateurService) {
        this.utilisateurService = utilisateurService;
    }

    /** Ex. pour l'admin : GET /api/utilisateurs?pieceVerifiee=false&role=CLIENT (pièces à vérifier). */
    @GetMapping
    public List<UtilisateurResponse> lister(
            @RequestParam(name = "role", required = false) Role role,
            @RequestParam(name = "pieceVerifiee", required = false) Boolean pieceVerifiee) {
        return utilisateurService.lister(role, pieceVerifiee).stream().map(UtilisateurResponse::from).toList();
    }

    @GetMapping("/{id}")
    public UtilisateurResponse consulter(@PathVariable("id") Long id) {
        return UtilisateurResponse.from(utilisateurService.trouver(id));
    }

    @PutMapping("/{id}")
    public UtilisateurResponse modifierProfil(@PathVariable("id") Long id, @Valid @RequestBody ProfilRequest requete) {
        return UtilisateurResponse.from(utilisateurService.modifierProfil(id, requete));
    }

    /** Action réservée aux ADMIN (à sécuriser avec Spring Security) : valide la pièce d'identité. */
    @PutMapping("/{id}/verifier-piece")
    public UtilisateurResponse verifierPiece(@PathVariable("id") Long id) {
        return UtilisateurResponse.from(utilisateurService.verifierPieceIdentite(id));
    }
}
