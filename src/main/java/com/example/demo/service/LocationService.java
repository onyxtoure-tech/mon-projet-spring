package com.example.demo.service;

import com.example.demo.dto.LocationRequest;
import com.example.demo.entity.Bien;
import com.example.demo.entity.Contrat;
import com.example.demo.entity.Location;
import com.example.demo.entity.Paiement;
import com.example.demo.entity.Utilisateur;
import com.example.demo.enums.Role;
import com.example.demo.enums.StatutBien;
import com.example.demo.enums.StatutLocation;
import com.example.demo.enums.StatutPaiement;
import com.example.demo.enums.TypePaiement;
import com.example.demo.exception.BadRequestException;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ForbiddenException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ContratRepository;
import com.example.demo.repository.LocationRepository;
import com.example.demo.repository.PaiementRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Parcours d'une location :
 * 1. le client choisit un bien : location EN_ATTENTE, bien RESERVE ;
 * 2. le contrat est créé puis signé par le client ;
 * 3. la caution et l'avance sont payées et validées ;
 * 4. la location passe EN_COURS et le bien LOUE (voir activerSiPret).
 */
@Service
@Transactional
public class LocationService {

    /** Tolérance pour comparer des montants stockés en double. */
    static final double EPSILON = 0.001;

    private final LocationRepository locationRepository;
    private final ContratRepository contratRepository;
    private final PaiementRepository paiementRepository;
    private final BienService bienService;
    private final UtilisateurService utilisateurService;

    public LocationService(LocationRepository locationRepository, ContratRepository contratRepository,
                           PaiementRepository paiementRepository, BienService bienService,
                           UtilisateurService utilisateurService) {
        this.locationRepository = locationRepository;
        this.contratRepository = contratRepository;
        this.paiementRepository = paiementRepository;
        this.bienService = bienService;
        this.utilisateurService = utilisateurService;
    }

    @Transactional(readOnly = true)
    public List<Location> lister(Long clientId, Long bienId, Long proprietaireId, StatutLocation statut) {
        Specification<Location> spec = (root, query, cb) -> cb.conjunction();

        if (clientId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("utilisateur").get("id"), clientId));
        }
        if (bienId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("bien").get("id"), bienId));
        }
        if (proprietaireId != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("bien").get("utilisateur").get("id"), proprietaireId));
        }
        if (statut != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("statutLocation"), statut));
        }
        return locationRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @Transactional(readOnly = true)
    public Location trouver(Long id) {
        return locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Location introuvable (id=" + id + ")"));
    }

    /**
     * Le client choisit un bien.
     * - Seul un CLIENT dont la pièce d'identité est vérifiée peut louer.
     * - Le bien doit être DISPONIBLE ; il passe à RESERVE, la location est EN_ATTENTE.
     */
    public Location creer(LocationRequest requete) {
        Utilisateur client = utilisateurService.trouver(requete.utilisateurId());
        if (client.getRole() != Role.CLIENT) {
            throw new ForbiddenException("Seul un utilisateur CLIENT peut louer un bien");
        }
        if (!client.isPieceVerifiee()) {
            throw new BusinessException(
                    "Votre pièce d'identité doit d'abord être vérifiée par un administrateur avant de louer");
        }

        Bien bien = bienService.trouver(requete.bienId());
        if (bien.getStatutBien() != StatutBien.DISPONIBLE) {
            throw new BusinessException("Ce bien n'est pas disponible (statut : " + bien.getStatutBien() + ")");
        }
        if (locationRepository.existsByBienId(bien.getId())) {
            // Conséquence du DBML : location.bien_id est UNIQUE, donc une seule location par bien au total.
            throw new BusinessException(
                    "Ce bien a déjà une location enregistrée : le modèle de données n'autorise qu'une location par bien");
        }
        if (!requete.dateFin().isAfter(requete.dateDebut())) {
            throw new BadRequestException("La date de fin doit être après la date de début");
        }

        Location location = new Location();
        location.setUtilisateur(client);
        location.setBien(bien);
        location.setDateDebut(requete.dateDebut());
        location.setDateFin(requete.dateFin());
        location.setLoyerMensuel(requete.loyerMensuel() != null ? requete.loyerMensuel() : bien.getPrix().doubleValue());
        location.setCaution(requete.caution() != null ? requete.caution() : 0.0);
        location.setAvanceMois(requete.avanceMois() != null ? requete.avanceMois() : 2);
        location.setStatutLocation(StatutLocation.EN_ATTENTE);

        bienService.definirStatut(bien, StatutBien.RESERVE);
        // saveAndFlush : si deux clients choisissent le même bien en même temps, la contrainte
        // d'unicité (bien_id) fait échouer le second ici, avec une erreur 409.
        return locationRepository.saveAndFlush(location);
    }

    /** Termine ou résilie une location en cours : le bien redevient DISPONIBLE. */
    public Location cloturer(Long id, StatutLocation nouveauStatut) {
        if (nouveauStatut != StatutLocation.TERMINEE && nouveauStatut != StatutLocation.RESILIEE) {
            throw new BadRequestException("Une location se clôture avec le statut TERMINEE ou RESILIEE");
        }
        Location location = trouver(id);
        if (location.getStatutLocation() != StatutLocation.EN_COURS) {
            throw new BusinessException(
                    "Seule une location EN_COURS peut être clôturée (statut actuel : " + location.getStatutLocation() + ")");
        }

        location.setStatutLocation(nouveauStatut);
        LocalDate aujourdhui = LocalDate.now();
        if (location.getDateFin().isAfter(aujourdhui) && !aujourdhui.isBefore(location.getDateDebut())) {
            location.setDateFin(aujourdhui);
        }
        bienService.definirStatut(location.getBien(), StatutBien.DISPONIBLE);
        return locationRepository.save(location);
    }

    /**
     * Annule une location EN_ATTENTE (le client renonce) : supprime la location, son contrat et ses
     * paiements non validés, et libère le bien. Impossible si un paiement a déjà été validé.
     */
    public void annuler(Long id) {
        Location location = trouver(id);
        if (location.getStatutLocation() != StatutLocation.EN_ATTENTE) {
            throw new BusinessException(
                    "Seule une location EN_ATTENTE peut être annulée (statut actuel : " + location.getStatutLocation() + ")");
        }
        List<Paiement> paiements = paiementRepository.findByLocationIdOrderByDatePaiementDesc(id);
        boolean paiementValide = paiements.stream().anyMatch(p -> p.getStatut() == StatutPaiement.VALIDE);
        if (paiementValide) {
            throw new BusinessException("Annulation impossible : des paiements ont déjà été validés");
        }

        Bien bien = location.getBien();
        paiementRepository.deleteAll(paiements);
        contratRepository.findByBienId(bien.getId()).ifPresent(contratRepository::delete);
        locationRepository.delete(location);
        locationRepository.flush();
        bienService.definirStatut(bien, StatutBien.DISPONIBLE);
    }

    /**
     * Règle d'activation : la location EN_ATTENTE passe EN_COURS (et le bien LOUE) quand
     * - le contrat existe et a été signé par le client,
     * - la caution prévue est entièrement payée (paiements VALIDE de type CAUTION),
     * - l'avance (avance_mois x loyer mensuel) est entièrement payée (paiements VALIDE de type AVANCE).
     * Appelée après chaque signature de contrat et chaque validation de paiement.
     */
    public void activerSiPret(Location location) {
        if (location.getStatutLocation() != StatutLocation.EN_ATTENTE) {
            return;
        }
        Contrat contrat = contratRepository.findByBienId(location.getBien().getId()).orElse(null);
        if (contrat == null || !contrat.isSigneUtilisateur()) {
            return;
        }

        double cautionPayee = totalValide(location.getId(), TypePaiement.CAUTION);
        double avancePayee = totalValide(location.getId(), TypePaiement.AVANCE);
        if (cautionPayee + EPSILON >= valeur(location.getCaution())
                && avancePayee + EPSILON >= montantAvance(location)) {
            location.setStatutLocation(StatutLocation.EN_COURS);
            bienService.definirStatut(location.getBien(), StatutBien.LOUE);
        }
    }

    /** Montant de l'avance à payer à l'entrée : avance_mois x loyer mensuel. */
    public static double montantAvance(Location location) {
        return (location.getAvanceMois() != null ? location.getAvanceMois() : 0) * location.getLoyerMensuel();
    }

    public static double valeur(Double montant) {
        return montant != null ? montant : 0.0;
    }

    private double totalValide(Long locationId, TypePaiement type) {
        return paiementRepository.findByLocationIdOrderByDatePaiementDesc(locationId).stream()
                .filter(p -> p.getStatut() == StatutPaiement.VALIDE && p.getTypePaiement() == type)
                .mapToDouble(Paiement::getMontantVerse)
                .sum();
    }
}
