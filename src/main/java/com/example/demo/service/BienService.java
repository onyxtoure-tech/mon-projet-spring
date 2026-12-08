package com.example.demo.service;

import com.example.demo.dto.BienRequest;
import com.example.demo.entity.Bien;
import com.example.demo.entity.Utilisateur;
import com.example.demo.enums.Role;
import com.example.demo.enums.StatutBien;
import com.example.demo.enums.TypeBien;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.BienRepository;
import com.example.demo.repository.LocationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BienService {

    private final BienRepository bienRepository;
    private final LocationRepository locationRepository;
    private final UtilisateurService utilisateurService;

    public BienService(BienRepository bienRepository, LocationRepository locationRepository,
                       UtilisateurService utilisateurService) {
        this.bienRepository = bienRepository;
        this.locationRepository = locationRepository;
        this.utilisateurService = utilisateurService;
    }

    /** Catalogue : tous les filtres sont facultatifs. */
    @Transactional(readOnly = true)
    public Page<Bien> rechercher(StatutBien statut, TypeBien type, String ville,
                                 Integer prixMin, Integer prixMax, Long proprietaireId, Pageable pageable) {
        Specification<Bien> spec = (root, query, cb) -> cb.conjunction();

        if (statut != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("statutBien"), statut));
        }
        if (type != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("type"), type));
        }
        if (ville != null && !ville.isBlank()) {
            String motif = "%" + ville.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.<String>get("ville")), motif));
        }
        if (prixMin != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.<Integer>get("prix"), prixMin));
        }
        if (prixMax != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.<Integer>get("prix"), prixMax));
        }
        if (proprietaireId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("utilisateur").get("id"), proprietaireId));
        }
        return bienRepository.findAll(spec, pageable);
    }

    @Transactional(readOnly = true)
    public Bien trouver(Long id) {
        return bienRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bien introuvable (id=" + id + ")"));
    }

    /**
     * Ajout d'un bien : réservé aux ADMIN. Le bien appartient à un PROPRIETAIRE dont la pièce est vérifiée.
     * Le PROPRIETAIRE ne fait que posséder le bien : il ne l'ajoute, ne le modifie et ne le supprime pas.
     */
    public Bien creer(BienRequest requete) {
        Utilisateur administrateur = utilisateurService.trouverAdmin(requete.administrateurId());
        Utilisateur proprietaire = verifierProprietaire(requete.proprietaireId());

        Bien bien = new Bien();
        bien.setAdministrateur(administrateur);
        bien.setUtilisateur(proprietaire);
        copier(requete, bien);
        // Un nouveau bien est disponible, sauf s'il est explicitement créé en maintenance.
        bien.setStatutBien(requete.statutBien() == StatutBien.MAINTENANCE
                ? StatutBien.MAINTENANCE : StatutBien.DISPONIBLE);
        return bienRepository.save(bien);
    }

    /** Modification : réservée aux ADMIN. Le propriétaire ne peut changer que tant que le bien n'a aucune location. */
    public Bien modifier(Long id, BienRequest requete) {
        utilisateurService.trouverAdmin(requete.administrateurId());
        Bien bien = trouver(id);

        if (!bien.getUtilisateur().getId().equals(requete.proprietaireId())) {
            if (locationRepository.existsByBienId(id)) {
                throw new BusinessException(
                        "Ce bien a une location enregistrée : son propriétaire ne peut plus être changé");
            }
            bien.setUtilisateur(verifierProprietaire(requete.proprietaireId()));
        }

        StatutBien nouveauStatut = requete.statutBien();
        if (nouveauStatut != null && nouveauStatut != bien.getStatutBien()) {
            boolean statutGereParLesLocations = bien.getStatutBien() == StatutBien.RESERVE
                    || bien.getStatutBien() == StatutBien.LOUE
                    || nouveauStatut == StatutBien.RESERVE
                    || nouveauStatut == StatutBien.LOUE;
            if (statutGereParLesLocations) {
                throw new BusinessException(
                        "Les statuts RESERVE et LOUE sont gérés automatiquement par les locations "
                                + "(seuls DISPONIBLE et MAINTENANCE peuvent être modifiés à la main)");
            }
            bien.setStatutBien(nouveauStatut);
        }

        copier(requete, bien);
        return bienRepository.save(bien);
    }

    /** Suppression : réservée aux ADMIN, et seulement si le bien n'a jamais eu de location. */
    public void supprimer(Long id, Long administrateurId) {
        utilisateurService.trouverAdmin(administrateurId);
        Bien bien = trouver(id);
        if (locationRepository.existsByBienId(id)) {
            throw new BusinessException(
                    "Ce bien a une location enregistrée, il ne peut pas être supprimé. Passez-le en MAINTENANCE à la place.");
        }
        bienRepository.delete(bien);
    }

    /** Utilisé par LocationService pour passer un bien à RESERVE / LOUE / DISPONIBLE. */
    public void definirStatut(Bien bien, StatutBien statut) {
        bien.setStatutBien(statut);
        bienRepository.save(bien);
    }

    /** Le propriétaire d'un bien doit avoir le rôle PROPRIETAIRE et une pièce d'identité vérifiée (recto + verso). */
    private Utilisateur verifierProprietaire(Long proprietaireId) {
        Utilisateur proprietaire = utilisateurService.trouver(proprietaireId);
        if (proprietaire.getRole() != Role.PROPRIETAIRE) {
            throw new BusinessException("L'utilisateur " + proprietaireId + " n'est pas un PROPRIETAIRE");
        }
        if (!proprietaire.isPieceVerifiee()) {
            throw new BusinessException(
                    "La pièce d'identité du propriétaire doit d'abord être vérifiée par un ADMIN (recto et verso)");
        }
        return proprietaire;
    }

    private void copier(BienRequest requete, Bien bien) {
        bien.setTitre(requete.titre().trim());
        bien.setDescription(requete.description());
        bien.setVille(requete.ville());
        bien.setQuartier(requete.quartier());
        bien.setAdresse(requete.adresse().trim());
        bien.setType(requete.type());
        bien.setNbrpiece(requete.nbrpiece());
        bien.setSurface(requete.surface());
        bien.setPrix(requete.prix());
        bien.setImage(requete.image());
    }
}
