# CiviTrack — Plan de correction UML consolidé V16

Date : 12 décembre 2026
Base : `main` après PR #3 et nettoyage post-merge
Branche de travail : `civitrack-uml-consolidation-v16`

## Objectif

Consolider les décisions du registre CF-01 à CF-27 dans les sources UML canoniques, sans commencer l'implémentation Java et sans modifier `main` directement.

## Fichiers canoniques concernés

| Source actuelle | Fichier cible |
|---|---|
| Architecture V2 | `PUML/CiviTrack_Architecture_V2.puml` |
| Class Diagram V14 | `PUML/CiviTrack_Diagramme_Classes_V14.puml` |
| Use Case V13 | `PUML/CiviTrack_Use_Case_Diagramme_General_V13.puml` |
| Control Flow V12 | `PUML/CiviTrack_Control_Flow_V12.puml` |

Les fichiers gardent leur nom de base pendant la consolidation; la version du dossier d'audit indique le niveau de révision. Un renommage global ne sera pas mélangé aux corrections métier.

## 1. Class Diagram

### Défauts confirmés
- CF-06 : corriger l'association Citoyen–Signalement pour exprimer 0..1 citoyen lié par Signalement et 0..* Signalements par Citoyen.
- CF-12 : rendre l'historique initial obligatoire : `Signalement "1" -- "1..*" HistoriqueStatut`.
- CF-21 : ajouter une association réflexive entre un doublon et son Signalement original.

### Modèle et méthodes à intégrer
- CF-05/24 : distinguer `prioriteSuggeree` et `priorite` (cette dernière nullable jusqu'à la validation); représenter les réponses persistées au questionnaire avec une classe `ReponseQuestionnaire` associée au Signalement.
- CF-10 : ajouter `enregistrerTravaux(description, observation)` à Intervention.
- CF-13 : placer `programmerIntervention(...)` dans InterventionService (service applicatif), pas dans l'entité Intervention.
- CF-18 : renommer le rôle `createur` en `citoyenLie`.
- CF-15 : ajouter la contrainte catégorie/pièce jointe : APRES_INTERVENTION exige une Intervention; AVANT_INTERVENTION est rattachée au Signalement.
- CF-17 : formaliser les préconditions d'Affectation : Service actif, compétence compatible et couverture géographique.
- CF-19 : garantir la cohérence du lien Notification–Intervention–Signalement lorsqu'ils sont tous deux présents.
- CF-22 : interdire auto-parenté et cycles dans la hiérarchie ZoneGeographique.
- CF-23 : documenter validation de transition et autorisation côté Service Layer, avec mise à jour du statut et HistoriqueStatut atomiques.

### Cycle de vie Intervention
- Reporter : conserver la même Intervention, mettre à jour la date et conserver le statut REPORTEE jusqu'au démarrage; le Signalement reste INTERVENTION_PROGRAMMEE.
- Annuler : conserver l'enregistrement avec statut ANNULEE; si aucune intervention active ne subsiste, le Signalement revient à AFFECTE_AU_SERVICE_COMPETENT selon la règle métier retenue.
- Terminer : enregistrer les travaux avant de passer à TERMINEE; ne jamais résoudre automatiquement le Signalement.
- Reprogrammer après annulation : créer une nouvelle Intervention liée à la même Affectation.

La synchronisation exacte entre statut d'Intervention et statut de Signalement sera explicitée dans le Control Flow et vérifiée contre l'enum existant; aucun nouveau statut Signalement n'est ajouté.

## 2. Architecture

- CF-11 : ajouter StatistiquesService et NotificationService dans la couche Services métier.
- Décrire StatistiquesService comme responsable des agrégations globales et par Service.
- Décrire NotificationService comme responsable de la création, du destinataire, du canal, du suivi d'envoi et de l'orchestration Email/SMS.
- Les passerelles Email/SMS restent des systèmes externes de transport; elles ne portent pas la logique métier.
- CF-01/25 : expliciter que la détermination de ZoneGeographique est une responsabilité backend/service, basée sur les coordonnées et des limites administratives; prévoir une sélection manuelle validée en cas d'échec.
- La carte OSM reste une fonction d'affichage des tuiles et n'est pas la source d'appartenance administrative.

## 3. Use Case

- Conserver les UC existants lorsqu'ils couvrent déjà les opérations.
- Vérifier l'alignement des UC04/UC08 (questionnaire), UC23/UC24 (priorité finale), UC35 à UC41 (cycle d'intervention), UC43 à UC45 (notifications), UC48 (décision de résolution).
- N'ajouter aucun doublon de cas d'utilisation. Ajouter seulement les notes/contraintes nécessaires si le diagramme ne peut pas porter une règle transversale.

## 4. Control Flow

- CF-01/25 : après réception des coordonnées, résoudre la ZoneGeographique via les limites administratives; fallback de sélection manuelle validée; lier exactement une Zone au Signalement avant INSERT.
- CF-02/26 : pour une création authentifiée, dériver Citoyen depuis le contexte d'authentification backend; ne jamais accepter citoyenId fourni par le client comme preuve d'identité; création anonyme sans lien Citoyen.
- CF-03/12 : créer l'historique initial dans la même transaction que le Signalement : ancienStatut=null, nouveauStatut=EN_ATTENTE_VALIDATION, date=création, acteur=Citoyen authentifié ou null en anonyme.
- CF-05/24 : enregistrer les réponses et la priorité suggérée; laisser l'Administrateur définir la priorité finale pendant validation.
- CF-09/04/16 : préciser les effets reporter/annuler/terminer et la conservation des anciennes interventions.
- CF-10 : enregistrer descriptionTravaux et observation avant terminerIntervention.
- CF-17 : vérifier activité, compétence et couverture du Service avant l'affectation.
- CF-19/23 : vérifier les liens de notification et réaliser statut + historique dans une même transaction avec contrôle d'autorisation.

Le Control Flow de création reste centré sur la création, l'annulation transactionnelle et la réconciliation des fichiers. Les autres workflows feront l'objet de séquences distinctes si nécessaires au dossier; ils ne seront pas artificiellement fusionnés dans la séquence de création.

## 5. Points explicitement hors périmètre UML

À vérifier pendant le développement, sans bloquer la conception :
- version réelle de MySQL, sémantique de GET_LOCK, session JDBC et comportement du pool;
- géocodage/jeu de limites administratives réellement disponible et précision GPS;
- algorithme et seuils de calcul de priorité;
- politique technique de conservation, chiffrement et stockage des fichiers;
- délais, retries et observabilité Email/SMS;
- performances des requêtes statistiques.

## 6. Validation requise avant merge

1. Contrôle des quatre sources après modification.
2. `plantuml -checkonly` sur les quatre sources et toutes les pages du Control Flow.
3. Export SVG.
4. Inspection visuelle, en particulier densité et connecteurs inter-packages.
5. Contrôle transversal des acteurs, statuts, associations, multiplicités, méthodes et contraintes.
6. Mise à jour du rapport d'audit avec les résultats réellement obtenus.
7. PR vers main; aucun merge automatique.

## 7. État

Ce document est le plan consolidé. Les corrections ont été appliquées sur cette branche aux quatre sources canoniques. La compilation/rendu des versions corrigées reste à exécuter et à documenter; aucune réussite n'est présumée.
