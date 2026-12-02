package com.example.demo.controller;

import com.example.demo.dto.LocationRequest;
import com.example.demo.dto.LocationResponse;
import com.example.demo.enums.StatutLocation;
import com.example.demo.service.LocationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    /**
     * Filtres facultatifs : clientId (« mes locations »), proprietaireId (locations de mes biens),
     * bienId, statut.
     */
    @GetMapping
    public List<LocationResponse> lister(
            @RequestParam(name = "clientId", required = false) Long clientId,
            @RequestParam(name = "bienId", required = false) Long bienId,
            @RequestParam(name = "proprietaireId", required = false) Long proprietaireId,
            @RequestParam(name = "statut", required = false) StatutLocation statut) {
        return locationService.lister(clientId, bienId, proprietaireId, statut).stream()
                .map(LocationResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public LocationResponse consulter(@PathVariable("id") Long id) {
        return LocationResponse.from(locationService.trouver(id));
    }

    /** Le client choisit un bien : location EN_ATTENTE, bien RESERVE. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LocationResponse creer(@Valid @RequestBody LocationRequest requete) {
        return LocationResponse.from(locationService.creer(requete));
    }

    @PutMapping("/{id}/terminer")
    public LocationResponse terminer(@PathVariable("id") Long id) {
        return LocationResponse.from(locationService.cloturer(id, StatutLocation.TERMINEE));
    }

    @PutMapping("/{id}/resilier")
    public LocationResponse resilier(@PathVariable("id") Long id) {
        return LocationResponse.from(locationService.cloturer(id, StatutLocation.RESILIEE));
    }

    /** Le client renonce avant l'activation : supprime la location EN_ATTENTE et libère le bien. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void annuler(@PathVariable("id") Long id) {
        locationService.annuler(id);
    }
}
