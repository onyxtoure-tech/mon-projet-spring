package com.example.demo.controller;

import com.example.demo.dto.BienRequest;
import com.example.demo.dto.BienResponse;
import com.example.demo.dto.PageResponse;
import com.example.demo.enums.StatutBien;
import com.example.demo.enums.TypeBien;
import com.example.demo.service.BienService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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

@RestController
@RequestMapping("/api/biens")
public class BienController {

    private final BienService bienService;

    public BienController(BienService bienService) {
        this.bienService = bienService;
    }

    /**
     * Catalogue paginé. Filtres facultatifs. Exemple :
     * GET /api/biens?statut=DISPONIBLE&type=APPARTEMENT&ville=Abidjan&prixMax=300000&page=0&size=12&sort=prix,asc
     */
    @GetMapping
    public PageResponse<BienResponse> lister(
            @RequestParam(name = "statut", required = false) StatutBien statut,
            @RequestParam(name = "type", required = false) TypeBien type,
            @RequestParam(name = "ville", required = false) String ville,
            @RequestParam(name = "prixMin", required = false) Integer prixMin,
            @RequestParam(name = "prixMax", required = false) Integer prixMax,
            @RequestParam(name = "proprietaireId", required = false) Long proprietaireId,
            @PageableDefault(size = 12, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(
                bienService.rechercher(statut, type, ville, prixMin, prixMax, proprietaireId, pageable)
                        .map(BienResponse::from));
    }

    @GetMapping("/{id}")
    public BienResponse consulter(@PathVariable("id") Long id) {
        return BienResponse.from(bienService.trouver(id));
    }

    /** Ajout d'un bien : réservé aux ADMIN (administrateurId dans le corps), au nom d'un PROPRIETAIRE (proprietaireId). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BienResponse creer(@Valid @RequestBody BienRequest requete) {
        return BienResponse.from(bienService.creer(requete));
    }

    /** Modification : réservée aux ADMIN (administrateurId dans le corps). */
    @PutMapping("/{id}")
    public BienResponse modifier(@PathVariable("id") Long id, @Valid @RequestBody BienRequest requete) {
        return BienResponse.from(bienService.modifier(id, requete));
    }

    /** DELETE /api/biens/{id}?administrateurId=... (réservé aux ADMIN). */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable("id") Long id,
                          @RequestParam(name = "administrateurId") Long administrateurId) {
        bienService.supprimer(id, administrateurId);
    }
}
