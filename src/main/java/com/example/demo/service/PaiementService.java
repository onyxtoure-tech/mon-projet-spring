package com.example.demo.service;

import com.example.demo.dto.PaiementRequest;
import com.example.demo.entity.Contrat;
import com.example.demo.entity.Location;
import com.example.demo.entity.Paiement;
import com.example.demo.entity.Utilisateur;
import com.example.demo.enums.Role;
import com.example.demo.enums.StatutLocation;
import com.example.demo.enums.StatutPaiement;
import com.example.demo.enums.TypePaiement;
import com.example.demo.exception.BadRequestException;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ForbiddenException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ContratRepository;
import com.example.demo.repository.PaiementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Trois types de paiement (colonne typ_paie) :
 * - CAUTION : plafonnée à location.caution ;
 * - AVANCE  : plafonnée à avance_mois x loyer mensuel ;
 * - LOYER   : par numero_echeance (1 à echeance_mois du contrat), plafonné au loyer mensuel, uniquement
 *             quand la location est EN_COURS.
 * Les paiements partiels sont acceptés tant que le plafond n'est pas dépassé.
 * Un paiement naît EN_ATTENTE (enregistré par le client ou un ADMIN) ; sa validation, réservée aux ADMIN,
 * lui attribue un numéro de reçu. Le propriétaire n'intervient pas dans les paiements.
 */
@Service
@Transactional
public class PaiementService {

    private final PaiementRepository paiementRepository;
    private final ContratRepository contratRepository;
    private final LocationService locationService;
    private final UtilisateurService utilisateurService;

    public PaiementService(PaiementRepository paiementRepository, ContratRepository contratRepository,
                           LocationService locationService, UtilisateurService utilisateurService) {
        this.paiementRepository = paiementRepository;
        this.contratRepository = contratRepository;
        this.locationService = locationService;
        this.utilisateurService = utilisateurService;
    }

    public Paiement enregistrer(Long locationId, PaiementRequest requete) {
        Location location = locationService.trouver(locationId);
        Utilisateur acteur = utilisateurService.trouver(requete.utilisateurId());

        boolean estClient = acteur.getId().equals(location.getUtilisateur().getId());
        if (!estClient && acteur.getRole() != Role.ADMIN) {
            throw new ForbiddenException(
                    "Seuls le client de la location ou un ADMIN peuvent enregistrer un paiement");
        }

        Contrat contrat = contratRepository.findByBienId(location.getBien().getId())
                .orElseThrow(() -> new BusinessException("Le contrat doit être créé avant le premier paiement"));
        if (location.getStatutLocation() != StatutLocation.EN_ATTENTE
                && location.getStatutLocation() != StatutLocation.EN_COURS) {
            throw new BusinessException(
                    "Impossible d'enregistrer un paiement : la location est " + location.getStatutLocation());
        }

        List<Paiement> existants = paiementRepository.findByLocationIdOrderByDatePaiementDesc(locationId);
        TypePaiement type = requete.typePaiement();
        double plafond;
        double dejaVerse;
        Integer echeance = null;

        if (type == TypePaiement.CAUTION) {
            plafond = LocationService.valeur(location.getCaution());
            if (plafond <= 0) {
                throw new BusinessException("Aucune caution n'est prévue pour cette location");
            }
            dejaVerse = total(existants, type, null);
        } else if (type == TypePaiement.AVANCE) {
            plafond = LocationService.montantAvance(location);
            if (plafond <= 0) {
                throw new BusinessException("Aucune avance n'est prévue pour cette location");
            }
            dejaVerse = total(existants, type, null);
        } else {
            if (location.getStatutLocation() != StatutLocation.EN_COURS) {
                throw new BusinessException(
                        "Les loyers se paient quand la location est EN_COURS (contrat signé, caution et avance validées)");
            }
            echeance = requete.numeroEcheance();
            if (echeance == null) {
                throw new BadRequestException("Le numéro d'échéance est obligatoire pour un paiement de loyer");
            }
            int nbEcheances = contrat.getEcheanceMois() != null ? contrat.getEcheanceMois() : 12;
            if (echeance > nbEcheances) {
                throw new BadRequestException(
                        "Le numéro d'échéance doit être compris entre 1 et " + nbEcheances + " (durée du contrat)");
            }
            plafond = location.getLoyerMensuel();
            dejaVerse = total(existants, type, echeance);
        }

        double reste = plafond - dejaVerse;
        if (requete.montantVerse() > reste + LocationService.EPSILON) {
            throw new BusinessException("Le montant dépasse le reste à payer (reste : " + formater(reste) + ")");
        }

        Paiement paiement = new Paiement();
        paiement.setUtilisateur(acteur);
        paiement.setLocation(location);
        paiement.setNumeroEcheance(echeance);
        paiement.setDatePaiement(requete.datePaiement() != null ? requete.datePaiement() : LocalDate.now());
        paiement.setMontantVerse(requete.montantVerse());
        paiement.setModePaiement(requete.modePaiement());
        paiement.setTypePaiement(type);
        paiement.setStatut(StatutPaiement.EN_ATTENTE);
        return paiementRepository.save(paiement);
    }

    @Transactional(readOnly = true)
    public List<Paiement> lister(Long locationId) {
        locationService.trouver(locationId); // 404 si la location n'existe pas
        return paiementRepository.findByLocationIdOrderByDatePaiementDesc(locationId);
    }

    @Transactional(readOnly = true)
    public Paiement trouver(Long id) {
        return paiementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Paiement introuvable (id=" + id + ")"));
    }

    /** Valide un paiement (ADMIN) : il reçoit un numéro de reçu, et la location peut passer EN_COURS. */
    public Paiement valider(Long id, Long administrateurId) {
        utilisateurService.trouverAdmin(administrateurId);
        Paiement paiement = trouver(id);
        if (paiement.getStatut() != StatutPaiement.EN_ATTENTE) {
            throw new BusinessException("Seul un paiement EN_ATTENTE peut être validé (statut actuel : " + paiement.getStatut() + ")");
        }
        paiement.setStatut(StatutPaiement.VALIDE);
        paiement.setReferenceRecu(String.format("REC-%d-%06d", LocalDate.now().getYear(), paiement.getId()));
        paiementRepository.save(paiement);

        locationService.activerSiPret(paiement.getLocation());
        return paiement;
    }

    /** Rejette un paiement (ADMIN). */
    public Paiement rejeter(Long id, Long administrateurId) {
        utilisateurService.trouverAdmin(administrateurId);
        Paiement paiement = trouver(id);
        if (paiement.getStatut() != StatutPaiement.EN_ATTENTE) {
            throw new BusinessException("Seul un paiement EN_ATTENTE peut être rejeté (statut actuel : " + paiement.getStatut() + ")");
        }
        paiement.setStatut(StatutPaiement.REJETE);
        return paiementRepository.save(paiement);
    }

    /** Somme des paiements non rejetés d'un type (et d'une échéance pour les loyers). */
    private double total(List<Paiement> paiements, TypePaiement type, Integer echeance) {
        return paiements.stream()
                .filter(p -> p.getStatut() != StatutPaiement.REJETE)
                .filter(p -> p.getTypePaiement() == type)
                .filter(p -> echeance == null || echeance.equals(p.getNumeroEcheance()))
                .mapToDouble(Paiement::getMontantVerse)
                .sum();
    }

    private String formater(double montant) {
        return BigDecimal.valueOf(montant).stripTrailingZeros().toPlainString();
    }
}
