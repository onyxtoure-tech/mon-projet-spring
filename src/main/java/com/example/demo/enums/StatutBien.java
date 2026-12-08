package com.example.demo.enums;

/**
 * Statut d'un bien (colonne biens.statut_bien).
 * RESERVE : un client a choisi le bien, la location est EN_ATTENTE (contrat et paiements à finaliser).
 */
public enum StatutBien {
    DISPONIBLE,
    RESERVE,
    LOUE,
    MAINTENANCE
}
