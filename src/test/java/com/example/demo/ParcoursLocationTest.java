package com.example.demo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Teste le parcours complet sur une base H2 en mémoire (aucun MySQL nécessaire) :
 * inscription, vérification de pièce, publication d'un bien, choix du bien, contrat,
 * caution + avance, signature, loyers, fin de location.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testimmo;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.seed.enabled=false"
})
class ParcoursLocationTest {

    private static final String MOT_DE_PASSE = "Passw0rd!";
    private static final AtomicLong SEQUENCE = new AtomicLong(System.currentTimeMillis());

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    // ------------------------------------------------------------------ les tests

    @Test
    void parcoursCompletChoixDuBienContratPuisPaiements() throws Exception {
        Compte proprio = inscrire("PROPRIETAIRE");
        Compte client = inscrire("CLIENT");
        Compte autre = inscrire("CLIENT");

        // Un propriétaire dont la pièce n'est pas vérifiée ne peut pas publier
        verifier(409, post("/api/biens", bienJson(proprio.id(), 250000)));
        verifier(200, put("/api/utilisateurs/" + proprio.id() + "/verifier-piece"));

        Rep bien = post("/api/biens", bienJson(proprio.id(), 250000));
        verifier(201, bien);
        long bienId = idRacine(bien.corps());
        assertTrue(bien.corps().contains("\"statutBien\":\"DISPONIBLE\""), bien.corps());

        // Le bien apparaît dans le catalogue des biens disponibles
        Rep catalogue = get("/api/biens?statut=DISPONIBLE&size=100");
        verifier(200, catalogue);
        assertTrue(catalogue.corps().contains("Appartement test parcours"), catalogue.corps());

        // Un client dont la pièce n'est pas vérifiée ne peut pas louer
        verifier(409, post("/api/locations", locationJson(client.id(), bienId)));
        verifier(200, put("/api/utilisateurs/" + client.id() + "/verifier-piece"));
        verifier(200, put("/api/utilisateurs/" + autre.id() + "/verifier-piece"));

        // Un PROPRIETAIRE ne peut pas louer
        verifier(403, post("/api/locations", locationJson(proprio.id(), bienId)));

        // 1. Choix du bien : location EN_ATTENTE, bien RESERVE
        Rep location = post("/api/locations", locationJson(client.id(), bienId));
        verifier(201, location);
        long locationId = idRacine(location.corps());
        assertTrue(location.corps().contains("\"statutLocation\":\"EN_ATTENTE\""), location.corps());
        assertTrue(get("/api/biens/" + bienId).corps().contains("\"statutBien\":\"RESERVE\""));

        // Un autre client ne peut plus choisir ce bien
        verifier(409, post("/api/locations", locationJson(autre.id(), bienId)));

        String base = "/api/locations/" + locationId;

        // Pas de paiement tant que le contrat n'existe pas
        verifier(409, post(base + "/paiements", paiementJson(client.id(), "CAUTION", null, 500000)));

        // 2. Contrat (un seul par bien)
        Rep contrat = post(base + "/contrat", "{}");
        verifier(201, contrat);
        long contratId = idRacine(contrat.corps());
        assertTrue(contrat.corps().contains("\"referenceContrat\":\"CTR-"), contrat.corps());
        assertTrue(contrat.corps().contains("\"signeUtilisateur\":false"), contrat.corps());
        assertTrue(contrat.corps().contains("\"echeanceMois\":12"), contrat.corps());
        verifier(409, post(base + "/contrat", "{}"));
        verifier(200, get(base + "/contrat"));

        // Un tiers (ni client, ni propriétaire, ni admin) ne peut pas enregistrer de paiement
        verifier(403, post(base + "/paiements", paiementJson(autre.id(), "CAUTION", null, 500000)));

        // Les loyers ne se paient pas avant l'activation de la location
        verifier(409, post(base + "/paiements", paiementJson(client.id(), "LOYER", 1, 100000)));

        // 3. Caution : le plafond est respecté, puis le paiement est validé avec un reçu
        verifier(409, post(base + "/paiements", paiementJson(client.id(), "CAUTION", null, 600000)));
        Rep caution = post(base + "/paiements", paiementJson(client.id(), "CAUTION", null, 500000));
        verifier(201, caution);
        assertTrue(caution.corps().contains("\"statut\":\"EN_ATTENTE\""), caution.corps());
        long cautionId = idRacine(caution.corps());
        Rep cautionValidee = put("/api/paiements/" + cautionId + "/valider");
        verifier(200, cautionValidee);
        assertTrue(cautionValidee.corps().contains("\"referenceRecu\":\"REC-"), cautionValidee.corps());
        verifier(409, put("/api/paiements/" + cautionId + "/valider"));

        // Avance : 2 mois x 250000
        Rep avance = post(base + "/paiements", paiementJson(client.id(), "AVANCE", null, 500000));
        verifier(201, avance);
        verifier(200, put("/api/paiements/" + idRacine(avance.corps()) + "/valider"));

        // Caution et avance sont payées, mais le contrat n'est pas signé : la location reste EN_ATTENTE
        assertTrue(get(base).corps().contains("\"statutLocation\":\"EN_ATTENTE\""));

        // 4. Signature : la location passe EN_COURS et le bien LOUE
        Rep signe = put("/api/contrats/" + contratId + "/signer");
        verifier(200, signe);
        assertTrue(signe.corps().contains("\"signeUtilisateur\":true"), signe.corps());
        assertTrue(get(base).corps().contains("\"statutLocation\":\"EN_COURS\""));
        assertTrue(get("/api/biens/" + bienId).corps().contains("\"statutBien\":\"LOUE\""));
        verifier(409, put("/api/contrats/" + contratId + "/signer"));

        // 5. Loyers : paiements partiels acceptés, plafonnés au loyer de l'échéance
        verifier(201, post(base + "/paiements", paiementJson(client.id(), "LOYER", 1, 100000)));
        verifier(409, post(base + "/paiements", paiementJson(client.id(), "LOYER", 1, 200000)));
        verifier(201, post(base + "/paiements", paiementJson(client.id(), "LOYER", 1, 150000)));
        verifier(400, post(base + "/paiements", paiementJson(client.id(), "LOYER", 13, 100000)));
        verifier(400, post(base + "/paiements", paiementJson(client.id(), "LOYER", null, 100000)));
        verifier(200, get(base + "/paiements"));

        // 6. Fin de la location : le bien redevient DISPONIBLE
        Rep fin = put(base + "/terminer");
        verifier(200, fin);
        assertTrue(fin.corps().contains("\"statutLocation\":\"TERMINEE\""), fin.corps());
        assertTrue(get("/api/biens/" + bienId).corps().contains("\"statutBien\":\"DISPONIBLE\""));

        // Conséquence du DBML (location.bien_id UNIQUE) : ce bien ne peut plus être loué une seconde fois
        verifier(409, post("/api/locations", locationJson(autre.id(), bienId)));
    }

    @Test
    void annulerUneLocationEnAttenteLiberelBien() throws Exception {
        Compte proprio = inscrire("PROPRIETAIRE");
        Compte client = inscrire("CLIENT");
        verifier(200, put("/api/utilisateurs/" + proprio.id() + "/verifier-piece"));
        verifier(200, put("/api/utilisateurs/" + client.id() + "/verifier-piece"));

        Rep bien = post("/api/biens", bienJson(proprio.id(), 120000));
        verifier(201, bien);
        long bienId = idRacine(bien.corps());

        Rep location = post("/api/locations", locationJson(client.id(), bienId));
        verifier(201, location);
        long locationId = idRacine(location.corps());
        verifier(201, post("/api/locations/" + locationId + "/contrat", "{}"));
        verifier(201, post("/api/locations/" + locationId + "/paiements",
                paiementJson(client.id(), "CAUTION", null, 100000)));

        // Le client renonce : location, contrat et paiements non validés sont supprimés
        verifier(204, supprimer("/api/locations/" + locationId));
        verifier(404, get("/api/locations/" + locationId));
        assertTrue(get("/api/biens/" + bienId).corps().contains("\"statutBien\":\"DISPONIBLE\""));

        // Le bien peut être choisi de nouveau
        verifier(201, post("/api/locations", locationJson(client.id(), bienId)));
    }

    @Test
    void connexionVerifieLeMotDePasseEtNeRenvoieJamaisLeMotDePasse() throws Exception {
        Compte compte = inscrire("CLIENT");

        Rep ok = post("/api/auth/connexion",
                "{\"email\":\"" + compte.email() + "\",\"motDePasse\":\"" + MOT_DE_PASSE + "\"}");
        verifier(200, ok);
        assertTrue(ok.corps().contains(compte.email()), ok.corps());
        assertTrue(ok.corps().contains("\"role\":\"CLIENT\""), ok.corps());
        assertFalse(ok.corps().contains("passwd"), ok.corps());
        assertFalse(ok.corps().contains(MOT_DE_PASSE), ok.corps());

        verifier(401, post("/api/auth/connexion",
                "{\"email\":\"" + compte.email() + "\",\"motDePasse\":\"mauvais-mot-de-passe\"}"));
    }

    @Test
    void erreursDeValidationEtRolesAdmin() throws Exception {
        // Un compte ADMIN ne se crée pas par inscription
        verifier(403, post("/api/auth/inscription", inscriptionJson("admin" + SEQUENCE.incrementAndGet() + "@example.com",
                "ADMIN", SEQUENCE.incrementAndGet())));

        // Données invalides : 400 avec le détail par champ
        Rep invalide = post("/api/auth/inscription", "{\"nom\":\"\"}");
        verifier(400, invalide);
        assertTrue(invalide.corps().contains("\"errors\""), invalide.corps());

        // Pièce d'identité obligatoire pour un CLIENT
        verifier(400, post("/api/auth/inscription",
                "{\"nom\":\"A\",\"prenom\":\"B\",\"email\":\"sans.piece" + SEQUENCE.incrementAndGet()
                        + "@example.com\",\"motDePasse\":\"" + MOT_DE_PASSE + "\",\"tel\":\"0700000000\"}"));

        // Ressource inconnue
        verifier(404, get("/api/biens/999999"));
    }

    // ------------------------------------------------------------------ outils

    private record Rep(int statut, String corps) {
    }

    private record Compte(long id, String email) {
    }

    private Rep appeler(MockHttpServletRequestBuilder requete) throws Exception {
        MockHttpServletResponse reponse = mvc.perform(requete).andReturn().getResponse();
        return new Rep(reponse.getStatus(), reponse.getContentAsString(StandardCharsets.UTF_8));
    }

    private Rep get(String url) throws Exception {
        return appeler(MockMvcRequestBuilders.get(url));
    }

    private Rep post(String url, String json) throws Exception {
        return appeler(MockMvcRequestBuilders.post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private Rep put(String url) throws Exception {
        return appeler(MockMvcRequestBuilders.put(url));
    }

    private Rep supprimer(String url) throws Exception {
        return appeler(MockMvcRequestBuilders.delete(url));
    }

    private void verifier(int statutAttendu, Rep reponse) {
        assertEquals(statutAttendu, reponse.statut(), "Réponse reçue : " + reponse.corps());
    }

    /** Lit l'id de l'objet racine du JSON (et non celui d'un objet imbriqué), quel que soit l'ordre des champs. */
    private static long idRacine(String json) {
        int profondeur = 0;
        boolean dansTexte = false;
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (dansTexte) {
                if (c == '\\') {
                    i++;
                } else if (c == '"') {
                    dansTexte = false;
                }
                continue;
            }
            if (c == '"') {
                if (profondeur == 1 && json.startsWith("\"id\"", i)) {
                    int debut = json.indexOf(':', i) + 1;
                    while (Character.isWhitespace(json.charAt(debut))) {
                        debut++;
                    }
                    int fin = debut;
                    while (fin < json.length() && Character.isDigit(json.charAt(fin))) {
                        fin++;
                    }
                    return Long.parseLong(json.substring(debut, fin));
                }
                dansTexte = true;
            } else if (c == '{' || c == '[') {
                profondeur++;
            } else if (c == '}' || c == ']') {
                profondeur--;
            }
        }
        throw new AssertionError("Aucun id à la racine de : " + json);
    }

    private Compte inscrire(String role) throws Exception {
        long n = SEQUENCE.incrementAndGet();
        String email = "u" + n + "@example.com";
        Rep reponse = post("/api/auth/inscription", inscriptionJson(email, role, n));
        verifier(201, reponse);
        return new Compte(idRacine(reponse.corps()), email);
    }

    private String inscriptionJson(String email, String role, long n) {
        return """
                {"nom":"Test","prenom":"Compte","email":"%s","motDePasse":"%s","tel":"0700000000","role":"%s","typePiece":"CNI","numeroPiece":"CNI-%d"}
                """.formatted(email, MOT_DE_PASSE, role, n);
    }

    private String bienJson(long utilisateurId, int prix) {
        return """
                {"utilisateurId":%d,"titre":"Appartement test parcours","ville":"Abidjan","adresse":"Rue de test","type":"APPARTEMENT","nbrpiece":3,"surface":70.5,"prix":%d}
                """.formatted(utilisateurId, prix);
    }

    private String locationJson(long utilisateurId, long bienId) {
        return """
                {"utilisateurId":%d,"bienId":%d,"dateDebut":"2026-12-01","dateFin":"2027-11-30","caution":500000,"avanceMois":2}
                """.formatted(utilisateurId, bienId);
    }

    private String paiementJson(long utilisateurId, String type, Integer echeance, int montant) {
        String numeroEcheance = echeance != null ? ",\"numeroEcheance\":" + echeance : "";
        return """
                {"utilisateurId":%d,"typePaiement":"%s","montantVerse":%d,"modePaiement":"MOBILE_MONEY"%s}
                """.formatted(utilisateurId, type, montant, numeroEcheance);
    }
}
