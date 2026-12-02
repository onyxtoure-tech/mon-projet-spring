package com.example.demo.service;

import com.example.demo.dto.ConnexionRequest;
import com.example.demo.dto.InscriptionRequest;
import com.example.demo.dto.ProfilRequest;
import com.example.demo.entity.Utilisateur;
import com.example.demo.enums.Role;
import com.example.demo.exception.BadRequestException;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ForbiddenException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.exception.UnauthorizedException;
import com.example.demo.repository.UtilisateurRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    public UtilisateurService(UtilisateurRepository utilisateurRepository, PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<Utilisateur> lister(Role role, Boolean pieceVerifiee) {
        return utilisateurRepository.findAll(Sort.by("nom", "prenom")).stream()
                .filter(u -> role == null || u.getRole() == role)
                .filter(u -> pieceVerifiee == null || u.isPieceVerifiee() == pieceVerifiee)
                .toList();
    }

    @Transactional(readOnly = true)
    public Utilisateur trouver(Long id) {
        return utilisateurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable (id=" + id + ")"));
    }

    /** Création de compte CLIENT ou PROPRIETAIRE (pièce d'identité obligatoire, vérifiée ensuite par un ADMIN). */
    public Utilisateur inscrire(InscriptionRequest requete) {
        Role role = requete.role() != null ? requete.role() : Role.CLIENT;
        if (role == Role.ADMIN) {
            throw new ForbiddenException("Un compte ADMIN ne peut pas être créé par inscription");
        }
        verifierPiece(requete.typePiece() != null, requete.numeroPiece(), role);

        String email = requete.email().trim().toLowerCase();
        if (utilisateurRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("Un compte avec l'email " + email + " existe déjà");
        }
        String numeroPiece = requete.numeroPiece().trim();
        if (utilisateurRepository.existsByNumeroPiece(numeroPiece)) {
            throw new BusinessException("Ce numéro de pièce d'identité est déjà enregistré");
        }

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setNom(requete.nom().trim());
        utilisateur.setPrenom(requete.prenom().trim());
        utilisateur.setEmail(email);
        utilisateur.setPasswd(passwordEncoder.encode(requete.motDePasse()));
        utilisateur.setTel(requete.tel().trim());
        utilisateur.setRole(role);
        utilisateur.setAdresse(requete.adresse());
        utilisateur.setTypePiece(requete.typePiece());
        utilisateur.setNumeroPiece(numeroPiece);
        utilisateur.setDocumentIdentite(requete.documentIdentite());
        utilisateur.setPieceVerifiee(false);
        return utilisateurRepository.save(utilisateur);
    }

    /**
     * Vérifie l'email et le mot de passe. Même message d'erreur dans les deux cas
     * pour ne pas révéler quels emails existent.
     */
    @Transactional(readOnly = true)
    public Utilisateur connecter(ConnexionRequest requete) {
        Utilisateur utilisateur = utilisateurRepository.findByEmailIgnoreCase(requete.email().trim()).orElse(null);
        if (utilisateur == null || !passwordEncoder.matches(requete.motDePasse(), utilisateur.getPasswd())) {
            throw new UnauthorizedException("Email ou mot de passe incorrect");
        }
        return utilisateur;
    }

    public Utilisateur modifierProfil(Long id, ProfilRequest requete) {
        Utilisateur utilisateur = trouver(id);

        boolean pieceChange = utilisateur.getRole() != Role.ADMIN
                && (requete.typePiece() != utilisateur.getTypePiece()
                || !String.valueOf(requete.numeroPiece()).trim().equals(String.valueOf(utilisateur.getNumeroPiece())));

        if (utilisateur.getRole() != Role.ADMIN) {
            verifierPiece(requete.typePiece() != null, requete.numeroPiece(), utilisateur.getRole());
        }
        if (pieceChange) {
            String numeroPiece = requete.numeroPiece().trim();
            if (!numeroPiece.equals(utilisateur.getNumeroPiece())
                    && utilisateurRepository.existsByNumeroPiece(numeroPiece)) {
                throw new BusinessException("Ce numéro de pièce d'identité est déjà enregistré");
            }
            utilisateur.setTypePiece(requete.typePiece());
            utilisateur.setNumeroPiece(numeroPiece);
            utilisateur.setPieceVerifiee(false); // la nouvelle pièce doit être revérifiée
        }

        utilisateur.setNom(requete.nom().trim());
        utilisateur.setPrenom(requete.prenom().trim());
        utilisateur.setTel(requete.tel().trim());
        utilisateur.setAdresse(requete.adresse());
        utilisateur.setDocumentIdentite(requete.documentIdentite());
        return utilisateurRepository.save(utilisateur);
    }

    /** Action d'un ADMIN : valide la pièce d'identité (nécessaire pour louer ou publier un bien). */
    public Utilisateur verifierPieceIdentite(Long id) {
        Utilisateur utilisateur = trouver(id);
        if (utilisateur.getRole() == Role.ADMIN) {
            throw new BusinessException("Un compte ADMIN n'a pas de pièce d'identité à vérifier");
        }
        if (utilisateur.getTypePiece() == null || utilisateur.getNumeroPiece() == null) {
            throw new BusinessException("Cet utilisateur n'a pas renseigné sa pièce d'identité");
        }
        utilisateur.setPieceVerifiee(true);
        return utilisateurRepository.save(utilisateur);
    }

    private void verifierPiece(boolean typeRenseigne, String numeroPiece, Role role) {
        if (!typeRenseigne || numeroPiece == null || numeroPiece.isBlank()) {
            throw new BadRequestException(
                    "Le type et le numéro de pièce d'identité sont obligatoires pour un compte " + role);
        }
    }
}
