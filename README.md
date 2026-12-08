# Gestion immobilière — API Spring Boot 4

Back-end REST d'une application de gestion immobilière, généré à partir du DBML `base_immobiliere`
(5 tables : `utilisateur`, `biens`, `location`, `contrats`, `paiement`).

> **Statut** : ce projet a été écrit sans pouvoir être compilé ni lancé dans l'environnement de génération
> (Maven Central y était inaccessible). Le code a été contrôlé avec `javac` contre des doublures des
> bibliothèques (0 erreur) et le mapping a été comparé au DBML colonne par colonne, mais **le premier
> `mvn verify` chez toi est la vraie vérification**. Si une erreur apparaît, copie-la et elle sera corrigée.

## Prérequis

- **JDK 25** (c'est la version de ton `pom.xml` ; modifie `java.version` si tu as une autre version, 17 minimum)
- **Maven 3.9+** ou un IDE qui l'intègre
- **MySQL 8** avec une base vide `base_immobiliere` :
  ```sql
  CREATE DATABASE base_immobiliere CHARACTER SET utf8mb4;
  ```
  Identifiants dans `src/main/resources/application.properties` (ceux que tu m'as donnés).
  Les tables sont créées par Hibernate (`ddl-auto=update`).

## Démarrer

```bash
mvn verify               # compile + tests (les tests utilisent H2 en mémoire : MySQL n'est pas nécessaire)
mvn spring-boot:run      # démarre l'API sur http://localhost:8080
```

Au premier démarrage (table `utilisateur` vide) et si `app.seed.enabled=true`, 4 comptes et 9 biens de démonstration sont créés (les biens sont ajoutés par l'admin au nom du propriétaire).
Mot de passe de **tous** les comptes de démo : `Passw0rd!`

**Sans les données de démo** (`app.seed.enabled=false`) ou sur une base qui contient déjà des utilisateurs : `AdminInitial` crée quand même un administrateur s'il n'y en a aucun, avec `app.admin.email` / `app.admin.password` (par défaut `admin@immobilier.test` / `Passw0rd!`). Changez ces valeurs avant toute mise en ligne.

| Compte | Rôle | Pièce vérifiée |
|---|---|---|
| admin@immobilier.test | ADMIN (a ajouté les 9 biens) | — |
| proprietaire@immobilier.test | PROPRIETAIRE (propriétaire des 9 biens) | oui (recto + verso) |
| client@immobilier.test | CLIENT | oui (recto + verso) |
| client2@immobilier.test | CLIENT | non, sans scan (la vérification sera refusée tant que recto et verso manquent) |

> **Si tu as déjà lancé la version précédente** : repars d'une base vide (`DROP DATABASE base_immobiliere; CREATE DATABASE base_immobiliere CHARACTER SET utf8mb4;`). La colonne `biens.administrateur_id` est obligatoire et `utilisateur.document_identite` est remplacée par `document_recto` et `document_verso`.

> Mets `app.seed.enabled=false` avant toute mise en production : ces comptes ont un mot de passe connu.

## Structure

```
src/main/java/com/example/demo/
├── DemoApplication.java
├── entity/       Utilisateur, Bien, Location, Contrat, Paiement (+ BaseEntity)
├── enums/        Role, TypePiece, TypeBien, StatutBien, StatutLocation, TypePaiement, ModePaiement, StatutPaiement
├── repository/   accès aux données (Spring Data JPA)
├── service/      règles de gestion
├── controller/   endpoints REST
├── dto/          requêtes et réponses JSON (le mot de passe n'y figure jamais)
├── exception/    erreurs JSON uniformes (400 / 401 / 403 / 404 / 409)
└── config/       CORS pour Next.js, BCrypt, données de démonstration
```

## Correspondance avec le DBML

- Noms de tables et de colonnes identiques au DBML (`@Table` / `@Column(name = ...)`), contraintes `unique` comprises.
- `utilisateur.role` (varchar) est géré comme l'enum **`Role` : `ADMIN`, `PROPRIETAIRE`, `CLIENT`**. Le PROPRIETAIRE ne fait que posséder des biens ; l'ADMIN les ajoute et vérifie les pièces.
- `utilisateur.document_recto` et `document_verso` (liens des scans) remplacent `document_identite`. `biens.administrateur_id` = l'ADMIN qui a ajouté le bien, `biens.utilisateur_id` = le PROPRIETAIRE qui le possède.
  Le défaut du DBML (`'UTILISATEUR'`) est remplacé par `CLIENT`.
- Les autres colonnes à valeurs fixes sont aussi des enums, stockées en texte : `type_piece` (CNI, PASSEPORT, ATTESTATION),
  `biens.type`, `biens.statut_bien`, `location.statut_location`, `paiement.typ_paie`, `paiement.mode_paiement`, `paiement.statut`.
- Les enums sont forcés en vrai `varchar` (`@JdbcTypeCode(SqlTypes.VARCHAR)`) : sans cela, Hibernate crée des colonnes `ENUM(...)`
  sur MySQL. Si tu ajoutes une valeur à un enum pendant le développement, supprime la table concernée pour qu'Hibernate la recrée.
- Montants : `prix` en entier, `loyer_mensuel`, `caution` et `montant_verse` en `double`, comme dans le DBML (prévu pour des FCFA entiers).

## ⚠️ À savoir : `location.bien_id` et `contrats.bien_id` sont UNIQUE

Dans le DBML, ces deux colonnes sont `unique` (relations 1—1 avec `biens`). Conséquence : **un bien ne peut avoir qu'une seule
location (et un seul contrat) au total**. Même après la fin d'une location, le même bien ne pourra plus être reloué
(l'API répond 409 avec un message clair). Si tu voulais seulement dire « une location concerne un seul bien », il faut une relation
1—N : dans `Location.java` et `Contrat.java`, remplace `@OneToOne` par `@ManyToOne`, retire `unique = true` du `@JoinColumn`,
et remplace les vérifications `existsByBienId` par des vérifications sur les statuts en cours. À me demander si tu veux que je le fasse.

## Parcours et règles de gestion

1. **Comptes** : un CLIENT s'inscrit lui-même (`POST /api/auth/inscription`, type et numéro de pièce obligatoires, pas de champ `role`).
   Un PROPRIETAIRE est créé par un ADMIN (`POST /api/utilisateurs/proprietaires`) ; un ADMIN est créé par un autre ADMIN (`POST /api/utilisateurs/administrateurs`, sans pièce d'identité) ; le **premier** est créé au démarrage par `AdminInitial` (lignes `app.admin.*` de `application.properties`), uniquement si aucun ADMIN n'existe encore.
2. **Vérification de la pièce** (`PUT /api/utilisateurs/{id}/verifier-piece?administrateurId=`, ADMIN uniquement) : exige le **recto ET le verso**.
   Changer le type, le numéro, le recto ou le verso remet la vérification à zéro. Obligatoire pour louer (CLIENT) ou posséder un bien (PROPRIETAIRE).
3. **Ajout d'un bien** (`POST /api/biens`, ADMIN uniquement) : `administrateurId` (qui ajoute) + `proprietaireId` (PROPRIETAIRE vérifié). Le bien est `DISPONIBLE`.
   Le propriétaire ne peut ni ajouter, ni modifier, ni supprimer.
4. **Choix du bien** (`POST /api/locations`) : CLIENT vérifié uniquement, bien `DISPONIBLE`.
   La location est `EN_ATTENTE` et le bien passe à `RESERVE`.
5. **Contrat** (`POST /api/locations/{id}/contrat`) : référence `CTR-2026-00012`, à faire signer (`PUT /api/contrats/{id}/signer`).
6. **Paiements** (`POST /api/locations/{id}/paiements`, le contrat doit exister), trois types (`typePaiement`) :
   - `CAUTION` : plafonnée à `location.caution` ;
   - `AVANCE` : plafonnée à `avance_mois × loyer_mensuel` ;
   - `LOYER` : par `numeroEcheance` (1 à `echeance_mois`), plafonné au loyer, possible seulement quand la location est `EN_COURS`.
   Les paiements partiels sont acceptés. Un paiement naît `EN_ATTENTE` ; sa validation (`PUT /api/paiements/{id}/valider?administrateurId=`, ADMIN uniquement) lui donne un reçu `REC-2026-000042`.
7. **Activation automatique** : la location passe `EN_COURS` (et le bien `LOUE`) quand le contrat est signé **et** que la caution et
   l'avance sont entièrement validées.
8. **Fin** : `PUT /api/locations/{id}/terminer` ou `/resilier` (bien `DISPONIBLE`). Avant l'activation, le client peut renoncer avec
   `DELETE /api/locations/{id}` (supprime location, contrat et paiements non validés, et libère le bien).

> Les règles 4 à 8 (surtout l'activation et les plafonds) sont des choix faits à partir des colonnes du DBML : à confirmer ou ajuster.

## Endpoints

| Méthode | URL | Rôle |
|---|---|---|
| POST | `/api/auth/inscription` | Créer un compte CLIENT |
| POST | `/api/utilisateurs/proprietaires` | Créer un PROPRIETAIRE (ADMIN, `administrateurId` dans le corps) |
| POST | `/api/utilisateurs/administrateurs` | Créer un ADMIN (ADMIN, `administrateurId` dans le corps ; pas de pièce d'identité) |
| POST | `/api/fichiers` | Envoyer une image (multipart, champ `fichier`, 5 Mo max) → `{ "url": "http://…/uploads/….jpg" }`, à recopier dans `bien.image`, `documentRecto` ou `documentVerso` |
| POST | `/api/auth/connexion` | Vérifier email + mot de passe (voir l'avertissement ci-dessous) |
| GET | `/api/utilisateurs` | Lister (filtres `role`, `pieceVerifiee`) |
| GET / PUT | `/api/utilisateurs/{id}` | Consulter / modifier son profil |
| PUT | `/api/utilisateurs/{id}/verifier-piece?administrateurId=` | Valider la pièce (ADMIN, recto + verso requis) |
| GET | `/api/biens` | Catalogue paginé. Filtres : `statut`, `type`, `ville`, `prixMin`, `prixMax`, `proprietaireId` ; `page`, `size`, `sort` |
| GET | `/api/biens/{id}` | Détail d'un bien |
| POST / PUT | `/api/biens`, `/api/biens/{id}` | Ajouter / modifier (ADMIN : `administrateurId` + `proprietaireId`) |
| DELETE | `/api/biens/{id}?administrateurId=` | Supprimer (ADMIN, si aucune location) |
| GET | `/api/locations` | Lister (filtres `clientId`, `proprietaireId`, `bienId`, `statut`) |
| GET | `/api/locations/{id}` | Détail (avec le bien et le client) |
| **POST** | **`/api/locations`** | **Le client choisit un bien** |
| PUT | `/api/locations/{id}/terminer`, `/resilier` | Clôturer une location EN_COURS |
| DELETE | `/api/locations/{id}` | Annuler une location EN_ATTENTE |
| **POST** | **`/api/locations/{id}/contrat`** | **Créer le contrat** (corps `{}` accepté) |
| GET | `/api/locations/{id}/contrat`, `/api/contrats/{id}` | Consulter le contrat |
| PUT | `/api/contrats/{id}/signer` | Le client signe |
| **POST** | **`/api/locations/{id}/paiements`** | **Enregistrer un paiement** |
| GET | `/api/locations/{id}/paiements`, `/api/paiements/{id}` | Historique / détail |
| PUT | `/api/paiements/{id}/valider?administrateurId=`, `/rejeter?administrateurId=` | Valider (reçu) ou rejeter (ADMIN) |

### Exemple de parcours (avec les comptes de démo : admin = 1, propriétaire = 2, client = 3)

```http
GET  /api/biens?statut=DISPONIBLE&page=0&size=12

POST /api/locations
{ "utilisateurId": 3, "bienId": 1, "dateDebut": "2026-12-01", "dateFin": "2027-11-30", "caution": 500000, "avanceMois": 2 }

POST /api/locations/1/contrat
{}

POST /api/locations/1/paiements
{ "utilisateurId": 3, "typePaiement": "CAUTION", "montantVerse": 500000, "modePaiement": "MOBILE_MONEY" }

PUT  /api/paiements/1/valider?administrateurId=1   (puis idem pour l'AVANCE : 2 × 250000)
PUT  /api/contrats/1/signer          → la location passe EN_COURS, le bien LOUE

POST /api/locations/1/paiements
{ "utilisateurId": 3, "typePaiement": "LOYER", "numeroEcheance": 1, "montantVerse": 100000, "modePaiement": "ESPECES" }
```

Réponse paginée du catalogue : `{ "content": [...], "page": 0, "size": 12, "totalElements": 9, "totalPages": 1 }`.

Format de toutes les erreurs : `{ "timestamp": "...", "status": 409, "message": "Ce bien n'est pas disponible (statut : RESERVE)" }`
(+ `"errors": { "champ": "message" }` pour les erreurs 400 de validation).

## ⚠️ Pas de sécurité d'accès pour l'instant

Ton `pom.xml` contient seulement `spring-security-crypto` (hachage BCrypt des mots de passe), pas Spring Security complet :

- `POST /api/auth/connexion` vérifie l'email et le mot de passe mais **ne délivre ni jeton ni session** : elle sert à récupérer l'`id` et le
  `role` de l'utilisateur pour le front. **Elle ne protège aucun autre endpoint.**
- Les actions réservées dans les règles (ajouter un bien, vérifier une pièce, valider un paiement…) sont donc **ouvertes à tout appelant** : l'`administrateurId` / `utilisateurId` envoyé
  dans les requêtes est contrôlé (rôle ADMIN exigé) mais pas authentifié.

Prochaine étape recommandée : `spring-boot-starter-security` + JWT, pour identifier l'utilisateur à partir du jeton et restreindre chaque endpoint par rôle.

## Pour le front-end Next.js

- **CORS** : `http://localhost:3000` est autorisé (`app.cors.allowed-origins`).
- **Types TypeScript** prêts à copier : [`docs/api-types.ts`](docs/api-types.ts) (modèles, requêtes, format d'erreur, petit client `fetch`).
- Variable conseillée côté Next.js : `NEXT_PUBLIC_API_URL=http://localhost:8080/api`.

## Pas encore inclus

- Authentification JWT et autorisation par rôle (voir ci-dessus)
- Génération du contrat en PDF (le champ `document` attend une URL). L'envoi des photos et des scans (recto/verso) existe : `POST /api/fichiers` ; les scans restent toutefois dans le dossier public `/uploads/`, à protéger avant une mise en production
- Authentification par jeton (JWT) : l'API vérifie le rôle de l'`administrateurId` fourni, pas l'identité de l'appelant
- Liste des loyers impayés
