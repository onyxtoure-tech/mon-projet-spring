package com.example.demo.controller;

import com.example.demo.dto.PaiementRequest;
import com.example.demo.dto.PaiementResponse;
import com.example.demo.service.PaiementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PaiementController {

    private final PaiementService paiementService;

    public PaiementController(PaiementService paiementService) {
        this.paiementService = paiementService;
    }

    /** Enregistre un paiement (statut EN_ATTENTE) : CAUTION, AVANCE ou LOYER. */
    @PostMapping("/api/locations/{locationId}/paiements")
    @ResponseStatus(HttpStatus.CREATED)
    public PaiementResponse enregistrer(@PathVariable("locationId") Long locationId,
                                        @Valid @RequestBody PaiementRequest requete) {
        return PaiementResponse.from(paiementService.enregistrer(locationId, requete));
    }

    /** Historique des paiements d'une location (le plus récent d'abord). */
    @GetMapping("/api/locations/{locationId}/paiements")
    public List<PaiementResponse> lister(@PathVariable("locationId") Long locationId) {
        return paiementService.lister(locationId).stream().map(PaiementResponse::from).toList();
    }

    @GetMapping("/api/paiements/{id}")
    public PaiementResponse consulter(@PathVariable("id") Long id) {
        return PaiementResponse.from(paiementService.trouver(id));
    }

    /** Réservé aux ADMIN : numéro de reçu attribué, la location peut passer EN_COURS. ?administrateurId=... */
    @PutMapping("/api/paiements/{id}/valider")
    public PaiementResponse valider(@PathVariable("id") Long id,
                                    @RequestParam(name = "administrateurId") Long administrateurId) {
        return PaiementResponse.from(paiementService.valider(id, administrateurId));
    }

    /** Réservé aux ADMIN. ?administrateurId=... */
    @PutMapping("/api/paiements/{id}/rejeter")
    public PaiementResponse rejeter(@PathVariable("id") Long id,
                                    @RequestParam(name = "administrateurId") Long administrateurId) {
        return PaiementResponse.from(paiementService.rejeter(id, administrateurId));
    }
}
