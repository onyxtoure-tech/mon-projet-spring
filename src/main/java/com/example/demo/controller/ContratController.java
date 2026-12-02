package com.example.demo.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.ContratRequest;
import com.example.demo.dto.ContratResponse;
import com.example.demo.service.ContratService;

import jakarta.validation.Valid;

@RestController
public class ContratController {

    private final ContratService contratService;

    public ContratController(ContratService contratService) {
        this.contratService = contratService;
    }

    /** Crée le contrat d'une location EN_ATTENTE. Le corps peut être {} : tout est facultatif. */
    @PostMapping("/api/locations/{locationId}/contrat")
    @ResponseStatus(HttpStatus.CREATED)
    public ContratResponse creer(@PathVariable("locationId") Long locationId,
                                 @Valid @RequestBody ContratRequest requete) {
        return contratService.creer(locationId, requete);
    }

    @GetMapping("/api/locations/{locationId}/contrat")
    public ContratResponse consulterParLocation(@PathVariable("locationId") Long locationId) {
        return contratService.consulterParLocation(locationId);
    }

    @GetMapping("/api/contrats/{id}")
    public ContratResponse consulter(@PathVariable("id") Long id) {
        return contratService.consulter(id);
    }

    /** Le client signe son contrat. */
    @PutMapping("/api/contrats/{id}/signer")
    public ContratResponse signer(@PathVariable("id") Long id) {
        return contratService.signer(id);
    }
}
