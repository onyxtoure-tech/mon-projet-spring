package com.example.demo.entity;

import com.example.demo.enums.Role;
import com.example.demo.enums.TypePiece;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Table utilisateur : un seul modèle pour les ADMIN, les PROPRIETAIRE et les CLIENT.
 * Le rôle (enum) est stocké en texte dans la colonne varchar "role".
 * Le PROPRIETAIRE ne fait que posséder des biens ; seul un ADMIN les ajoute et vérifie les pièces.
 */
@Entity
@Table(name = "utilisateur")
public class Utilisateur extends BaseEntity {

    @Column(name = "nom", nullable = false)
    private String nom;

    @Column(name = "prenom", nullable = false)
    private String prenom;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    /** Mot de passe haché avec BCrypt, jamais renvoyé par l'API. */
    @Column(name = "passwd", nullable = false)
    private String passwd;

    @Column(name = "tel", nullable = false, length = 50)
    private String tel;

    // @JdbcTypeCode(VARCHAR) : force une vraie colonne varchar (comme dans le DBML),
    // sans quoi Hibernate crée une colonne ENUM(...) sur MySQL.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "role", nullable = false, length = 100)
    private Role role = Role.CLIENT;

    @Column(name = "adresse")
    private String adresse;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "type_piece", length = 100)
    private TypePiece typePiece;

    @Column(name = "numero_piece", unique = true, length = 100)
    private String numeroPiece;

    /** Chemin ou URL du scan du RECTO de la pièce d'identité. */
    @Column(name = "document_recto")
    private String documentRecto;

    /** Chemin ou URL du scan du VERSO de la pièce d'identité. */
    @Column(name = "document_verso")
    private String documentVerso;

    /**
     * Passe à true quand un ADMIN a vérifié la pièce. Impossible sans le recto ET le verso.
     * Obligatoire pour louer (CLIENT) ou pour posséder un bien (PROPRIETAIRE).
     */
    @Column(name = "piece_verifiee")
    private boolean pieceVerifiee = false;

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswd() {
        return passwd;
    }

    public void setPasswd(String passwd) {
        this.passwd = passwd;
    }

    public String getTel() {
        return tel;
    }

    public void setTel(String tel) {
        this.tel = tel;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public TypePiece getTypePiece() {
        return typePiece;
    }

    public void setTypePiece(TypePiece typePiece) {
        this.typePiece = typePiece;
    }

    public String getNumeroPiece() {
        return numeroPiece;
    }

    public void setNumeroPiece(String numeroPiece) {
        this.numeroPiece = numeroPiece;
    }

    public String getDocumentRecto() {
        return documentRecto;
    }

    public void setDocumentRecto(String documentRecto) {
        this.documentRecto = documentRecto;
    }

    public String getDocumentVerso() {
        return documentVerso;
    }

    public void setDocumentVerso(String documentVerso) {
        this.documentVerso = documentVerso;
    }

    public boolean isPieceVerifiee() {
        return pieceVerifiee;
    }

    public void setPieceVerifiee(boolean pieceVerifiee) {
        this.pieceVerifiee = pieceVerifiee;
    }
}
