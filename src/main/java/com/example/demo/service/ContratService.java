package com.example.demo.service;

import com.example.demo.dto.ContratRequest;
import com.example.demo.dto.ContratResponse;
import com.example.demo.entity.Contrat;
import com.example.demo.entity.Location;
import com.example.demo.enums.StatutLocation;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ContratRepository;
import com.example.demo.repository.LocationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
@Transactional
public class ContratService {

    private final ContratRepository contratRepository;
    private final LocationRepository locationRepository;
    private final LocationService locationService;

    public ContratService(ContratRepository contratRepository, LocationRepository locationRepository,
                          LocationService locationService) {
        this.contratRepository = contratRepository;
        this.locationRepository = locationRepository;
        this.locationService = locationService;
    }

    /** Crée le contrat d'une location EN_ATTENTE (un seul contrat par bien). Il reste à faire signer le client. */
    public ContratResponse creer(Long locationId, ContratRequest requete) {
        Location location = locationService.trouver(locationId);

        if (location.getStatutLocation() != StatutLocation.EN_ATTENTE) {
            throw new BusinessException(
                    "Le contrat se crée pendant que la location est EN_ATTENTE (statut actuel : "
                            + location.getStatutLocation() + ")");
        }
        if (contratRepository.existsByBienId(location.getBien().getId())) {
            throw new BusinessException("Ce bien a déjà un contrat");
        }

        LocalDate dateContrat = requete.dateContrat() != null ? requete.dateContrat() : LocalDate.now();
        int dureeMois = requete.echeanceMois() != null
                ? requete.echeanceMois()
                : (int) Math.max(1, ChronoUnit.MONTHS.between(location.getDateDebut(), location.getDateFin().plusDays(1)));

        Contrat contrat = new Contrat();
        contrat.setUtilisateur(location.getUtilisateur());
        contrat.setBien(location.getBien());
        // Un contrat par location : l'id de la location donne une référence unique.
        contrat.setReferenceContrat(String.format("CTR-%d-%05d", dateContrat.getYear(), location.getId()));
        contrat.setTypeContrat(requete.typeContrat());
        contrat.setDateContrat(dateContrat);
        contrat.setEcheanceMois(dureeMois);
        contrat.setDocument(requete.document());
        contrat.setSigneUtilisateur(false);
        return versReponse(contratRepository.save(contrat));
    }

    @Transactional(readOnly = true)
    public ContratResponse consulter(Long contratId) {
        return versReponse(trouver(contratId));
    }

    @Transactional(readOnly = true)
    public ContratResponse consulterParLocation(Long locationId) {
        Location location = locationService.trouver(locationId);
        Contrat contrat = contratRepository.findByBienId(location.getBien().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Aucun contrat pour la location " + locationId));
        return versReponse(contrat);
    }

    /** Le client signe son contrat. La location peut alors passer EN_COURS si la caution et l'avance sont validées. */
    public ContratResponse signer(Long contratId) {
        Contrat contrat = trouver(contratId);
        if (contrat.isSigneUtilisateur()) {
            throw new BusinessException("Ce contrat est déjà signé");
        }
        contrat.setSigneUtilisateur(true);
        contratRepository.save(contrat);

        locationRepository.findByBienId(contrat.getBien().getId()).ifPresent(locationService::activerSiPret);
        return versReponse(contrat);
    }

    private Contrat trouver(Long contratId) {
        return contratRepository.findById(contratId)
                .orElseThrow(() -> new ResourceNotFoundException("Contrat introuvable (id=" + contratId + ")"));
    }

    private ContratResponse versReponse(Contrat contrat) {
        Long locationId = locationRepository.findByBienId(contrat.getBien().getId())
                .map(Location::getId)
                .orElse(null);
        return ContratResponse.from(contrat, locationId);
    }
}
