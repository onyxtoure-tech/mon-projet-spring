package com.example.demo.entity;

import com.example.demo.enums.StatutLocation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;

/**
 * Table location.
 * Selon le DBML, location.bien_id est UNIQUE (relation 1—1 avec biens) :
 * un bien ne peut donc avoir qu'une seule ligne de location au total.
 */
@Entity
@Table(name = "location")
public class Location extends BaseEntity {

    @OneToOne(optional = false)
    @JoinColumn(name = "bien_id", nullable = false, unique = true)
    private Bien bien;

    /** Le client qui loue (role = CLIENT avec pièce vérifiée). */
    @ManyToOne(optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    @Column(name = "loyer_mensuel", nullable = false)
    private Double loyerMensuel;

    @Column(name = "caution")
    private Double caution = 0.0;

    /** Nombre de mois de loyer payés d'avance à l'entrée. */
    @Column(name = "avance_mois")
    private Integer avanceMois = 2;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "statut_location", length = 50)
    private StatutLocation statutLocation = StatutLocation.EN_ATTENTE;

    public Bien getBien() {
        return bien;
    }

    public void setBien(Bien bien) {
        this.bien = bien;
    }

    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public void setUtilisateur(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDate dateDebut) {
        this.dateDebut = dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDate dateFin) {
        this.dateFin = dateFin;
    }

    public Double getLoyerMensuel() {
        return loyerMensuel;
    }

    public void setLoyerMensuel(Double loyerMensuel) {
        this.loyerMensuel = loyerMensuel;
    }

    public Double getCaution() {
        return caution;
    }

    public void setCaution(Double caution) {
        this.caution = caution;
    }

    public Integer getAvanceMois() {
        return avanceMois;
    }

    public void setAvanceMois(Integer avanceMois) {
        this.avanceMois = avanceMois;
    }

    public StatutLocation getStatutLocation() {
        return statutLocation;
    }

    public void setStatutLocation(StatutLocation statutLocation) {
        this.statutLocation = statutLocation;
    }
}
