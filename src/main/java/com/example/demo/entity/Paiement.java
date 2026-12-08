package com.example.demo.entity;

import com.example.demo.enums.ModePaiement;
import com.example.demo.enums.StatutPaiement;
import com.example.demo.enums.TypePaiement;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;

/** Table paiement. Plusieurs paiements règlent une location (N—1). */
@Entity
@Table(name = "paiement")
public class Paiement extends BaseEntity {

    /** L'utilisateur qui enregistre le paiement (le client qui paie, ou le propriétaire / l'admin qui le reçoit). */
    @ManyToOne(optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @ManyToOne(optional = false)
    @JoinColumn(name = "location_id", nullable = false)
    private Location location;

    /** Numéro du mois de loyer (1, 2, 3...) ; uniquement pour un paiement de type LOYER. */
    @Column(name = "numero_echeance")
    private Integer numeroEcheance;

    @Column(name = "date_paiement", nullable = false)
    private LocalDate datePaiement;

    @Column(name = "montant_verse", nullable = false)
    private Double montantVerse;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "mode_paiement", length = 100)
    private ModePaiement modePaiement;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "typ_paie", length = 100)
    private TypePaiement typePaiement;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "statut", length = 50)
    private StatutPaiement statut = StatutPaiement.EN_ATTENTE;

    /** Numéro de reçu, attribué quand le paiement est validé. */
    @Column(name = "reference_recu", unique = true)
    private String referenceRecu;

    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public void setUtilisateur(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
    }

    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    public Integer getNumeroEcheance() {
        return numeroEcheance;
    }

    public void setNumeroEcheance(Integer numeroEcheance) {
        this.numeroEcheance = numeroEcheance;
    }

    public LocalDate getDatePaiement() {
        return datePaiement;
    }

    public void setDatePaiement(LocalDate datePaiement) {
        this.datePaiement = datePaiement;
    }

    public Double getMontantVerse() {
        return montantVerse;
    }

    public void setMontantVerse(Double montantVerse) {
        this.montantVerse = montantVerse;
    }

    public ModePaiement getModePaiement() {
        return modePaiement;
    }

    public void setModePaiement(ModePaiement modePaiement) {
        this.modePaiement = modePaiement;
    }

    public TypePaiement getTypePaiement() {
        return typePaiement;
    }

    public void setTypePaiement(TypePaiement typePaiement) {
        this.typePaiement = typePaiement;
    }

    public StatutPaiement getStatut() {
        return statut;
    }

    public void setStatut(StatutPaiement statut) {
        this.statut = statut;
    }

    public String getReferenceRecu() {
        return referenceRecu;
    }

    public void setReferenceRecu(String referenceRecu) {
        this.referenceRecu = referenceRecu;
    }
}
