# CiviTrack — Rapport d'audit et de consolidation UML V16

Date : 12 décembre 2026
Branche : `civitrack-uml-consolidation-v16`
Base : `main`
État : corrections appliquées sur branche; validation PlantUML à exécuter après intégration du workflow mis à jour.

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

Le workflow mis à jour n'a pas encore produit de run pour cette branche. La validation PlantUML des nouvelles sources n'est donc pas déclarée PASS. Elle devra être confirmée par GitHub Actions après intégration du workflow, puis les SVG devront être inspectés visuellement.

## 8. Points à vérifier pendant le développement

- version MySQL, comportement GET_LOCK, session JDBC et pool;
- disponibilité, provenance et précision des limites administratives;
- algorithme et seuils de priorité;
- stockage et sécurité des fichiers;
- retries et observabilité Email/SMS;
- performance des statistiques.

## 9. État final de cette révision

- Corrections sources : appliquées sur la branche V16.
- `main` : non modifiée.
- PR : à ouvrir pour revue.
- Compilation/rendu des nouvelles versions : en attente; aucune réussite n'est présumée.
- Implémentation Java : non commencée.
