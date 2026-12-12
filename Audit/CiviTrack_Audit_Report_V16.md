# CiviTrack — Rapport d'audit et de consolidation UML V16

Date : 12 décembre 2026
Branche : `civitrack-uml-consolidation-v16`
Base : `main`
État : corrections de revue appliquées; validation PlantUML des derniers changements à confirmer par le run CI déclenché sur ce commit.

## 1. Sources consolidées

- `PUML/CiviTrack_Architecture_V2.puml`
- `PUML/CiviTrack_Diagramme_Classes_V14.puml`
- `PUML/CiviTrack_Use_Case_Diagramme_General_V13.puml`
- `PUML/CiviTrack_Control_Flow_V12.puml`

Les anciennes sources canoniques V1/V13/V12/V11 ont été remplacées sur cette branche par les nouvelles versions. L'historique Git conserve les versions précédentes.

## 2. Défauts UML corrigés

### CF-06 — Multiplicité Citoyen–Signalement
Correction de l'association pour exprimer qu'un Signalement possède au plus un Citoyen lié et qu'un Citoyen peut être lié à plusieurs Signalements. Le rôle est nommé `citoyenLie`, car un rattachement ultérieur ne prouve pas que ce Citoyen est le créateur initial.

### CF-12 — Historique initial
La multiplicité Signalement–HistoriqueStatut devient `1` vers `1..*`. Le Control Flow crée l'entrée initiale dans la transaction de création avec ancienStatut=null, nouveauStatut=EN_ATTENTE_VALIDATION, date de création et acteur authentifié ou null en anonyme.

### CF-21 — Signalement doublon
Ajout d'une association réflexive vers le Signalement original et de contraintes contre l'auto-référence, les chaînes de doublons et le référencement d'un autre doublon.

## 3. Modifications du Class Diagram V14

- Séparation de `prioriteSuggeree` et `priorite`; la priorité finale reste nullable jusqu'à la validation administrative.
- Ajout de `ReponseQuestionnaire`, persistée et associée au Signalement.
- Ajout de `enregistrerTravaux`, `reporterIntervention` et `annulerIntervention`.
- Ajout de la traçabilité de l'annulation (date et motif).
- Ajout de la géométrie administrative facultative à ZoneGeographique pour permettre la résolution spatiale.
- Ajout des contraintes sur pièces jointes, compatibilité Service, cohérence Notification, hiérarchie des Zones et autorisation des transitions.
- Aucun nouveau statut Signalement; aucun statut REOUVERT.

## 4. Modifications de l'Architecture V2

La couche Services métier inclut désormais :
- `StatistiquesService` pour les agrégations globales et par Service;
- `NotificationService` pour la création et l'orchestration des canaux;
- `ZoneGeographiqueService` pour déterminer la zone administrative depuis les coordonnées et les limites, avec sélection manuelle validée en secours.

Les passerelles Email/SMS restent des systèmes externes de transport.

## 5. Modifications du Use Case V13

Les cas d'utilisation existants sont conservés; aucune duplication n'a été ajoutée. Des notes précisent :
- questionnaire et priorité suggérée versus priorité finale;
- détermination de ZoneGeographique et distinction avec les tuiles OSM;
- rattachement sécurisé d'un Signalement anonyme;
- report, annulation et conservation des Interventions;
- enregistrement obligatoire des travaux avant terminaison.

## 6. Modifications du Control Flow V12

La séquence de création précise désormais :
- réponses questionnaire en entrée et persistance dans la même transaction;
- détermination automatique de la ZoneGeographique et fallback de sélection manuelle validée;
- extraction du Citoyen depuis le contexte d'authentification Backend; aucun citoyenId fourni par le client n'est une preuve d'identité;
- priorité suggérée calculée par l'application, priorité finale non définie avant validation;
- insertion de l'HistoriqueStatut initial obligatoire;
- catégorie AVANT_INTERVENTION pour les pièces jointes ajoutées à la création.

Les séquences d'annulation transactionnelle et de réconciliation des fichiers sont conservées.

## 7. Workflow de validation

Le workflow a été mis à jour pour :
- valider les quatre nouveaux chemins sous `PUML/`;
- inclure la branche de consolidation;
- conserver les contrôles `plantuml -checkonly`, export SVG et contrôle du nombre de pages attendues.

Validation V16 après corrections REV16-01 à REV16-05 : Run #48967209588 PASS sur le commit `bd5f503d59f55ca06dc3cf79a41fd673f4fb2847`; quatre sources validées, dix SVG générés et artifact téléversé. Inspection visuelle effectuée : Architecture et Use Case complets; Class Diagram très large/dense, lisible avec zoom; les cinq pages de séquence et les deux séquences auxiliaires sont générées sans erreur observée.

## 8. Points à vérifier pendant le développement

- version MySQL, comportement GET_LOCK, session JDBC et pool;
- disponibilité, provenance et précision des limites administratives;
- algorithme et seuils de priorité;
- stockage et sécurité des fichiers;
- retries et observabilité Email/SMS;
- performance des statistiques.

## 9. Revue PR #4 — REV16-01 à REV16-05

- REV16-01 : harmoniser les états, le numéro du run et l'état du PR dans ce rapport.
- REV16-02 : synchroniser le plan de correction avec les travaux réellement effectués.
- REV16-03 : ajouter QuestionnaireService à l'Architecture et au Class Diagram; centraliser validation et calcul de priorité dans ce service.
- REV16-04 : orienter explicitement l'association réflexive du doublon vers son original et documenter les rôles/multiplicités.
- REV16-05 : valider complétude, codes de questions et valeurs des réponses avant toute transaction; ne calculer la priorité suggérée qu'après validation.

Les cinq corrections REV16-01 à REV16-05 ont été appliquées et leur CI passe. La seconde revue a identifié REV16-06 : la validation du questionnaire précédait le contrôle d'idempotence. Elle a été déplacée après ce contrôle afin qu'un rejeu retourne son enregistrement existant même si la définition active du questionnaire a changé. Le dernier CI Run #48967410528 passe sur le commit `cf68d3b7de5e8b7b991bdce9992f75d2e15c82d7`.

## 10. État

- `main` : non modifiée.
- PR #4 : ouvert pour revue.
- Validation des corrections REV16-01 à REV16-05 : Run #48967209588 PASS.
- REV16-06 : correction appliquée et validée par Run #48967410528 PASS.
- Dernier artifact : dix SVG générés; quatre diagrammes/séquences sources compilés, sans erreur de rendu détectée.
- Implémentation Java : non commencée.
