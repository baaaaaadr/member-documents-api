# member-documents-api

Une API REST Spring Boot 4 qui gère les documents d'une association : cotisations annuelles avec reçus PDF numérotés, inscriptions aux événements avec billet QR code, contrôle des présences à l'entrée et attestations de participation.

*English version: [README.md](README.md)*

Le métier n'est pas inventé : il vient d'une plateforme associative que j'ai développée et que j'exploite en production pour une association professionnelle (Next.js et Supabase). Ce dépôt en réimplémente la partie documents en Java, avec les mêmes règles et les mêmes exigences de sécurité.

## Fonctionnalités

| Qui | Peut |
|---|---|
| Administrateur | créer des membres, enregistrer une cotisation (le numéro de reçu est attribué automatiquement), créer des événements, enregistrer les présences en scannant le QR code |
| Membre | se connecter, voir ses cotisations et télécharger chaque reçu (PDF), voir les événements et les places restantes, s'inscrire, télécharger son billet QR, télécharger son attestation une fois sa présence enregistrée |
| Tout autre appelant | rien : chaque route, sauf la connexion, exige un jeton valide |

## Technologies

- Java 21, Spring Boot 4.2 (Spring Framework 7, Spring Security 7, Hibernate 7)
- PostgreSQL 17, schéma géré par Flyway ; Hibernate se contente de valider le mapping
- Authentification sans session : l'API émet des JWT courts (HS256) et les valide en tant que serveur de ressources OAuth2 ; les rôles sont dans le jeton
- Apache PDFBox pour les reçus et attestations, ZXing pour les QR codes
- Tests : JUnit 5, MockMvc, AssertJ, Testcontainers (un vrai PostgreSQL dans Docker), couverture JaCoCo
- Intégration continue GitHub Actions, Dockerfile multi-étapes, Docker Compose

## Choix de conception

**Le document d'un autre membre ressemble à un document inexistant.** Un membre qui demande le reçu, le billet ou l'attestation d'un autre reçoit `404`, exactement comme pour un identifiant inconnu : impossible de sonder les identifiants. Appel anonyme : `401` ; membre sur une route d'administration : `403`. La matrice complète est testée dans [`AccessControlTests`](src/test/java/com/theswarmers/memberdocs/AccessControlTests.java).

**Des numéros de reçu sans trou ni doublon.** `R-2026-0001`, `R-2026-0002`... viennent d'un compteur par année, incrémenté par un `INSERT ... ON CONFLICT DO UPDATE ... RETURNING` atomique dans la transaction du paiement. Les paiements simultanés s'attendent, et un paiement qui échoue rend son numéro.

**La dernière place ne peut pas être vendue deux fois.** L'inscription verrouille la ligne de l'événement (`SELECT ... FOR UPDATE`) avant de compter les places. Le test lance 20 inscriptions simultanées sur un événement de 5 places et attend exactement 5 succès ; sans le verrou, le même test échoue (10 places vendues lors de notre essai).

**Le billet QR porte un secret, pas un identifiant.** Chaque inscription reçoit un UUID aléatoire (122 bits) ; le QR code ne contient que lui. Scanner deux fois est sans effet et signalé comme tel.

**La connexion ne révèle pas quels e-mails existent.** Mauvais mot de passe et e-mail inconnu donnent le même message, et les deux chemins comparent un hash de mot de passe pour prendre le même temps.

**Les documents sont générés, jamais stockés.** Reçus et attestations sont produits à la demande depuis la base : une correction des données se retrouve dans le document suivant.

## Lancer le projet

Prérequis : JDK 21 et Docker.

```bash
./mvnw spring-boot:test-run
# administrateur de démonstration (n'existe que dans ce conteneur) : admin@demo.local / demo-admin-password
```

Puis suivre [`api.http`](api.http), un parcours en dix étapes utilisable dans VS Code (REST Client) ou IntelliJ. Ou bien : `docker compose up --build`.

## Tester

```bash
./mvnw verify
```

22 tests d'intégration sur PostgreSQL 17 dans Docker, à travers la vraie chaîne de sécurité ; environ 93 % des lignes couvertes (rapport dans `target/site/jacoco/index.html`).

## Limites connues

- Les PDF utilisent la police Helvetica intégrée : les caractères hors alphabets d'Europe de l'Ouest sont remplacés par `?` (comportement testé). En production, on intégrerait une police TrueType Unicode.
- Pas de jeton de rafraîchissement ni de réinitialisation de mot de passe : hors du périmètre de ce service.

## Auteur

Hassan El Allali, [The Swarmers](https://theswarmers.com). Licence MIT.
