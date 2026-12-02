package com.example.demo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Table contrats. Selon le DBML, le contrat est rattaché à un utilisateur et à un bien
 * (contrats.bien_id UNIQUE) ; il n'a pas de colonne location_id : la location se retrouve par le bien.
 */
@Entity
@Table(name = "contrats")
public class Contrat extends BaseEntity {

    /** Le client qui signe. */
    @ManyToOne(optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @OneToOne(optional = false)
    @JoinColumn(name = "bien_id", nullable = false, unique = true)
    private Bien bien;

    /** Exemple : CTR-2026-00012. */
    @Column(name = "reference_contrat", nullable = false, unique = true)
    private String referenceContrat;

    @Column(name = "type_contrat", length = 100)
    private String typeContrat;

    @Column(name = "date_contrat", nullable = false)
    private LocalDate dateContrat;

    /** Durée du contrat en mois (= nombre d'échéances de loyer). */
    @Column(name = "echeance_mois")
    private Integer echeanceMois = 12;

    /** Chemin ou URL du document PDF du contrat (prévu pour plus tard). */
    @Column(name = "document")
    private String document;

    @Column(name = "signe_utilisateur")
    private boolean signeUtilisateur = false;

    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public void setUtilisateur(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
    }

    public Bien getBien() {
        return bien;
    }

    public void setBien(Bien bien) {
        this.bien = bien;
    }

    public String getReferenceContrat() {
        return referenceContrat;
    }

    public void setReferenceContrat(String referenceContrat) {
        this.referenceContrat = referenceContrat;
    }

    public String getTypeContrat() {
        return typeContrat;
    }

    public void setTypeContrat(String typeContrat) {
        this.typeContrat = typeContrat;
    }

    public LocalDate getDateContrat() {
        return dateContrat;
    }

    public void setDateContrat(LocalDate dateContrat) {
        this.dateContrat = dateContrat;
    }

    public Integer getEcheanceMois() {
        return echeanceMois;
    }

    public void setEcheanceMois(Integer echeanceMois) {
        this.echeanceMois = echeanceMois;
    }

    public String getDocument() {
        return document;
    }

    public void setDocument(String document) {
        this.document = document;
    }

    public boolean isSigneUtilisateur() {
        return signeUtilisateur;
    }

    public void setSigneUtilisateur(boolean signeUtilisateur) {
        this.signeUtilisateur = signeUtilisateur;
    }
}
