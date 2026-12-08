package com.example.demo.controller;

import com.example.demo.dto.ConnexionRequest;
import com.example.demo.dto.InscriptionRequest;
import com.example.demo.dto.UtilisateurResponse;
import com.example.demo.service.UtilisateurService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Inscription et connexion.
 * ATTENTION : la connexion vérifie l'email et le mot de passe mais ne délivre ni jeton ni session
 * (spring-security-crypto seul ne le permet pas). Elle sert à récupérer l'id et le rôle de l'utilisateur ;
 * elle ne protège pas les autres endpoints. Spring Security + JWT est l'étape suivante.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UtilisateurService utilisateurService;

    public AuthController(UtilisateurService utilisateurService) {
        this.utilisateurService = utilisateurService;
    }

    /** Inscription d'un CLIENT. Les PROPRIETAIRE sont créés par un ADMIN (POST /api/utilisateurs/proprietaires). */
    @PostMapping("/inscription")
    @ResponseStatus(HttpStatus.CREATED)
    public UtilisateurResponse inscription(@Valid @RequestBody InscriptionRequest requete) {
        return UtilisateurResponse.from(utilisateurService.inscrire(requete));
    }

    @PostMapping("/connexion")
    public UtilisateurResponse connexion(@Valid @RequestBody ConnexionRequest requete) {
        return UtilisateurResponse.from(utilisateurService.connecter(requete));
    }
}
