/**
 * Types TypeScript correspondant aux réponses de l'API (à copier dans ton projet Next.js,
 * par exemple dans src/types/api.ts).
 *
 * Notes :
 * - Les montants arrivent en nombres JSON (ex. 250000 ou 250000.0).
 * - Les dates "LocalDate" arrivent au format "2026-12-01".
 * - createdAt / updatedAt sont au format "2026-11-25T10:30:00.123456" (sans fuseau).
 * - L'API ne renvoie JAMAIS de mot de passe.
 */

export type Role = "ADMIN" | "PROPRIETAIRE" | "CLIENT";
export type TypePiece = "CNI" | "PASSEPORT" | "ATTESTATION";
export type TypeBien = "APPARTEMENT" | "VILLA" | "STUDIO" | "CHAMBRE" | "MAGASIN" | "BUREAU";
export type StatutBien = "DISPONIBLE" | "RESERVE" | "LOUE" | "MAINTENANCE";
export type StatutLocation = "EN_ATTENTE" | "EN_COURS" | "TERMINEE" | "RESILIEE";
export type TypePaiement = "CAUTION" | "AVANCE" | "LOYER";
export type ModePaiement = "ESPECES" | "MOBILE_MONEY" | "VIREMENT" | "CHEQUE";
export type StatutPaiement = "EN_ATTENTE" | "VALIDE" | "REJETE";

// ----------------------------------------------------------------- Réponses

export interface UtilisateurResume {
  id: number;
  nom: string;
  prenom: string;
}

export interface Utilisateur {
  id: number;
  nom: string;
  prenom: string;
  email: string;
  tel: string;
  role: Role;
  adresse: string | null;
  typePiece: TypePiece | null;
  numeroPiece: string | null;
  documentRecto: string | null; // lien du scan du recto
  documentVerso: string | null; // lien du scan du verso
  pieceVerifiee: boolean; // true seulement si recto ET verso fournis et validés par un ADMIN
  createdAt: string;
  updatedAt: string;
}

export interface Bien {
  id: number;
  titre: string;
  description: string | null;
  ville: string | null;
  quartier: string | null;
  adresse: string;
  type: TypeBien;
  nbrpiece: number | null;
  surface: number | null;
  prix: number; // loyer mensuel
  statutBien: StatutBien;
  image: string | null;
  proprietaire: UtilisateurResume; // celui qui possède le bien
  administrateur: UtilisateurResume; // l'ADMIN qui a ajouté le bien
  createdAt: string;
  updatedAt: string;
}

export interface Location {
  id: number;
  bien: Bien;
  client: UtilisateurResume;
  dateDebut: string;
  dateFin: string;
  loyerMensuel: number;
  caution: number;
  avanceMois: number;
  statutLocation: StatutLocation;
  createdAt: string;
  updatedAt: string;
}

export interface Contrat {
  id: number;
  referenceContrat: string; // ex. "CTR-2026-00012"
  typeContrat: string | null;
  dateContrat: string;
  echeanceMois: number;
  document: string | null;
  signeUtilisateur: boolean;
  locationId: number | null;
  bienId: number;
  client: UtilisateurResume;
  createdAt: string;
  updatedAt: string;
}

export interface Paiement {
  id: number;
  locationId: number;
  utilisateur: UtilisateurResume;
  numeroEcheance: number | null; // seulement pour un LOYER
  datePaiement: string;
  montantVerse: number;
  modePaiement: ModePaiement;
  typePaiement: TypePaiement;
  statut: StatutPaiement;
  referenceRecu: string | null; // attribué à la validation, ex. "REC-2026-000042"
  createdAt: string;
  updatedAt: string;
}

/** Réponse paginée du catalogue : GET /api/biens */
export interface PageResponse<T> {
  content: T[];
  page: number; // numéro de page, à partir de 0
  size: number;
  totalElements: number;
  totalPages: number;
}

/** Format de toutes les erreurs (400, 401, 403, 404, 409). `errors` n'existe que pour les erreurs de validation (400). */
export interface ApiError {
  timestamp: string;
  status: number;
  message: string;
  errors?: Record<string, string>;
}

// ----------------------------------------------------------------- Requêtes

/** POST /api/auth/inscription : crée toujours un CLIENT (pas de champ role) */
export interface InscriptionRequest {
  nom: string;
  prenom: string;
  email: string;
  motDePasse: string; // 8 caractères minimum
  tel: string;
  adresse?: string;
  typePiece: TypePiece;
  numeroPiece: string;
  documentRecto?: string;
  documentVerso?: string;
}

/** POST /api/utilisateurs/proprietaires : un ADMIN crée un PROPRIETAIRE (pièce à vérifier ensuite) */
export interface ProprietaireRequest extends InscriptionRequest {
  administrateurId: number;
}

/** POST /api/utilisateurs/administrateurs : un ADMIN crée un autre ADMIN (sans pièce d'identité). */
export interface AdministrateurRequest {
  administrateurId: number;
  nom: string;
  prenom: string;
  email: string;
  motDePasse: string;
  tel: string;
  adresse?: string;
}

/** PUT /api/utilisateurs/{id} : changer le type, le numéro, le recto ou le verso remet pieceVerifiee à false */
export interface ProfilRequest {
  nom: string;
  prenom: string;
  tel: string;
  adresse?: string;
  typePiece?: TypePiece;
  numeroPiece?: string;
  documentRecto?: string;
  documentVerso?: string;
}

/** POST /api/auth/connexion */
export interface ConnexionRequest {
  email: string;
  motDePasse: string;
}

/** POST /api/biens et PUT /api/biens/{id} : réservés aux ADMIN. DELETE : /api/biens/{id}?administrateurId= */
export interface BienRequest {
  administrateurId: number; // l'ADMIN qui ajoute ou modifie le bien
  proprietaireId: number; // le PROPRIETAIRE (pièce vérifiée) qui possède le bien
  titre: string;
  description?: string;
  ville?: string;
  quartier?: string;
  adresse: string;
  type: TypeBien;
  nbrpiece?: number;
  surface?: number;
  prix: number;
  image?: string;
  statutBien?: "DISPONIBLE" | "MAINTENANCE";
}

/** POST /api/locations : le client choisit un bien */
export interface LocationRequest {
  utilisateurId: number; // le client
  bienId: number;
  dateDebut: string; // "2026-12-01"
  dateFin: string; // "2027-11-30"
  loyerMensuel?: number; // par défaut : le prix du bien
  caution?: number; // par défaut : 0
  avanceMois?: number; // par défaut : 2
}

/** POST /api/locations/{id}/contrat (tous les champs sont facultatifs, le corps peut être {}) */
export interface ContratRequest {
  typeContrat?: string;
  dateContrat?: string;
  echeanceMois?: number;
  document?: string;
}

/** POST /api/locations/{id}/paiements */
export interface PaiementRequest {
  utilisateurId: number; // le client de la location ou un ADMIN (valider/rejeter : ?administrateurId=)
  typePaiement: TypePaiement;
  numeroEcheance?: number; // obligatoire pour LOYER (1 à echeanceMois)
  datePaiement?: string; // par défaut : aujourd'hui
  montantVerse: number;
  modePaiement: ModePaiement;
}

// ----------------------------------------------------------------- Exemple d'appel

const API_URL = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080/api";

export async function api<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${API_URL}${path}`, {
    headers: { "Content-Type": "application/json" },
    ...init,
  });
  if (!res.ok) {
    const erreur: ApiError = await res.json();
    throw erreur; // erreur.message est affichable tel quel, erreur.errors détaille les champs
  }
  return res.status === 204 ? (undefined as T) : res.json();
}

// Catalogue : api<PageResponse<Bien>>("/biens?statut=DISPONIBLE&page=0&size=12")
// Choix d'un bien : api<Location>("/locations", { method: "POST", body: JSON.stringify(locationRequest) })
