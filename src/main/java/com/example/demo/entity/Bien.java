package com.example.demo.entity;

import com.example.demo.enums.StatutBien;
import com.example.demo.enums.TypeBien;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Table biens.
 * - utilisateur_id    : le PROPRIETAIRE qui possède le bien ;
 * - administrateur_id : l'ADMIN qui a ajouté le bien.
 */
@Entity
@Table(name = "biens")
public class Bien extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @ManyToOne(optional = false)
    @JoinColumn(name = "administrateur_id", nullable = false)
    private Utilisateur administrateur;

    @Column(name = "titre", nullable = false)
    private String titre;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "ville", length = 100)
    private String ville;

    @Column(name = "quartier", length = 100)
    private String quartier;

    @Column(name = "adresse", nullable = false)
    private String adresse;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "type", nullable = false, length = 100)
    private TypeBien type;

    @Column(name = "nbrpiece")
    private Integer nbrpiece;

    @Column(name = "surface")
    private Double surface;

    /** Loyer mensuel du bien (entier, en FCFA). */
    @Column(name = "prix", nullable = false)
    private Integer prix;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "statut_bien", length = 50)
    private StatutBien statutBien = StatutBien.DISPONIBLE;

    @Column(name = "image")
    private String image;

    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public void setUtilisateur(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
    }

    public Utilisateur getAdministrateur() {
        return administrateur;
    }

    public void setAdministrateur(Utilisateur administrateur) {
        this.administrateur = administrateur;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getVille() {
        return ville;
    }

    public void setVille(String ville) {
        this.ville = ville;
    }

    public String getQuartier() {
        return quartier;
    }

    public void setQuartier(String quartier) {
        this.quartier = quartier;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public TypeBien getType() {
        return type;
    }

    public void setType(TypeBien type) {
        this.type = type;
    }

    public Integer getNbrpiece() {
        return nbrpiece;
    }

    public void setNbrpiece(Integer nbrpiece) {
        this.nbrpiece = nbrpiece;
    }

    public Double getSurface() {
        return surface;
    }

    public void setSurface(Double surface) {
        this.surface = surface;
    }

    public Integer getPrix() {
        return prix;
    }

    public void setPrix(Integer prix) {
        this.prix = prix;
    }

    public StatutBien getStatutBien() {
        return statutBien;
    }

    public void setStatutBien(StatutBien statutBien) {
        this.statutBien = statutBien;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }
}
