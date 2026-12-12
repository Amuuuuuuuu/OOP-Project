# CiviTrack — Modélisation relationnelle MySQL

> **Statut :** référentiel de conception relationnelle documenté, en attente de génération et de tests du DDL.  
> **Projet :** CiviTrack  
> **SGBD cible :** MySQL 8.4  
> **Modèle source :** Diagramme de classes CiviTrack V14 et décisions de conception validées pendant la préparation de l'implémentation.  
> **Périmètre :** modèle relationnel uniquement. Ce document ne prétend pas qu'une base SQL a déjà été créée ou testée.

---

## 1. Objectif et conventions

Ce document transforme les classes métier persistantes de CiviTrack en tables relationnelles MySQL. Il précise les clés primaires, clés étrangères, nullabilité, contraintes d'unicité, règles d'intégrité et responsabilités du Service Layer.

### 1.1 Conventions générales

- Identifiants techniques : `BIGINT UNSIGNED AUTO_INCREMENT`, sauf les clés héritées des sous-types qui reprennent la clé du parent.
- Encodage recommandé : `utf8mb4`.
- Moteur : `InnoDB`, afin de bénéficier des transactions et des clés étrangères.
- Dates : `DATETIME`, selon les conventions applicatives du projet.
- Booléens : `BOOLEAN` (alias MySQL de `TINYINT(1)`).
- Les mots de passe ne sont jamais stockés en clair : `mot_de_passe` contient uniquement un hash adapté au stockage des mots de passe.
- Les fichiers binaires sont conservés dans un stockage privé. MySQL conserve leurs métadonnées et leur chemin interne.
- Les suppressions en cascade sont évitées sur les données métier et historiques. Elles peuvent être utilisées sur les seules lignes d'association lorsque la suppression de ces associations est autorisée.
- Les valeurs des énumérations UML sont stockées sous forme de `VARCHAR` avec des contraintes `CHECK`, sauf décision ultérieure de créer des tables de référence.

### 1.2 Types métier à contrôler

Les valeurs suivantes doivent rester cohérentes avec les énumérations du diagramme V14 :

- **TypeProbleme** : les six valeurs définies dans l'énumération UML du projet. Les valeurs exactes doivent être reprises à l'identique lors du DDL.
- **Priorite** : `FAIBLE`, `MOYENNE`, `ELEVEE`, `CRITIQUE`.
- **StatutSignalement** : `EN_ATTENTE_VALIDATION`, `VALIDE`, `AFFECTE_AU_SERVICE_COMPETENT`, `INTERVENTION_PROGRAMMEE`, `EN_COURS_INTERVENTION`, `RESOLU`, `REJETE`, `DOUBLON`.
- **StatutIntervention** : `PLANIFIEE`, `EN_COURS`, `TERMINEE`, `ANNULEE`, `REPORTEE`.
- **StatutContestation** : `EN_ATTENTE`, `ACCEPTEE`, `REJETEE`.

> Les listes exactes des six valeurs de TypeProbleme doivent être copiées depuis l'énumération V14 au moment de produire le DDL. Il ne faut pas en inventer ou en déduire les libellés.

---

## 2. Inventaire des tables

| # | Table | Rôle |
|---:|---|---|
| 1 | `utilisateur` | Identité et authentification communes |
| 2 | `service` | Services administratifs compétents |
| 3 | `zone_geographique` | Référentiel géographique hiérarchique |
| 4 | `citoyen` | Spécialisation de Utilisateur |
| 5 | `employe` | Spécialisation de Utilisateur pour les employés |
| 6 | `agent` | Sous-type Agent |
| 7 | `administrateur` | Sous-type Administrateur |
| 8 | `competence_service` | Types de problèmes traités par un Service |
| 9 | `service_zone` | Couverture géographique des Services (association M:N) |
| 10 | `signalement` | Signalement citoyen et son état courant |
| 11 | `reponse_questionnaire` | Réponses persistées au questionnaire |
| 12 | `historique_statut` | Historique des changements de statut |
| 13 | `commentaire` | Commentaires des utilisateurs |
| 14 | `confirmation` | Confirmation d'un Signalement par un Citoyen |
| 15 | `contestation` | Contestation d'une résolution |
| 16 | `piece_jointe` | Métadonnées des fichiers associés |
| 17 | `affectation` | Affectation d'un Signalement à un Service |
| 18 | `intervention` | Intervention rattachée à une Affectation |
| 19 | `notification` | Notifications destinées aux utilisateurs |

Le référentiel compte **19 tables**, dont une table d'association explicite `service_zone`. `DefinitionQuestionnaire` demeure une définition métier chargée par le service de questionnaire ; elle n'est pas transformée automatiquement en table faute de décision de persistance distincte.

---

## 3. Description détaillée des tables

Les longueurs et types ci-dessous constituent la proposition technique de référence. Les contraintes indiquées doivent être reprises dans le DDL et testées sur MySQL 8.4.

### 3.1 `utilisateur`

Table mère commune aux Citoyens et Employés.

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_utilisateur` | BIGINT UNSIGNED | Non | PK, AUTO_INCREMENT |
| `nom` | VARCHAR(100) | Non | Nom |
| `prenom` | VARCHAR(100) | Non | Prénom |
| `email` | VARCHAR(254) | Non | UNIQUE |
| `telephone` | VARCHAR(20) | Oui | Téléphone |
| `mot_de_passe` | VARCHAR(255) | Non | Hash uniquement |
| `date_creation` | DATETIME | Non | DEFAULT CURRENT_TIMESTAMP |
| `actif` | BOOLEAN | Non | DEFAULT TRUE |

### 3.2 `service`

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_service` | BIGINT UNSIGNED | Non | PK, AUTO_INCREMENT |
| `nom` | VARCHAR(120) | Non | UNIQUE |
| `description` | TEXT | Oui | Description |
| `email` | VARCHAR(254) | Oui | Contact |
| `telephone` | VARCHAR(20) | Oui | Contact |
| `actif` | BOOLEAN | Non | DEFAULT TRUE |

**Décision de conception :** `service.nom` est UNIQUE, car le prototype représente chaque unité administrative par un nom distinct.

### 3.3 `zone_geographique`

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_zone` | BIGINT UNSIGNED | Non | PK, AUTO_INCREMENT |
| `id_zone_parent` | BIGINT UNSIGNED | Oui | FK auto-référente vers `zone_geographique.id_zone` |
| `nom` | VARCHAR(120) | Non | Nom de la zone |
| `type_zone` | VARCHAR(30) | Non | CHECK : GOUVERNORAT, DELEGATION, MUNICIPALITE, QUARTIER |
| `code_postal` | VARCHAR(20) | Oui | Code postal |
| `description` | TEXT | Oui | Description |
| `limites_geographiques` | GEOMETRY | Oui | Géométrie spatiale ; SRID à fixer explicitement au DDL |

Règles : une zone peut avoir zéro ou un parent et zéro à plusieurs enfants. Les auto-références et cycles dans la hiérarchie sont interdits. La prévention des cycles nécessite une validation applicative ou une procédure dédiée ; un simple CHECK ne suffit pas.

### 3.4 `citoyen`

Spécialisation de `utilisateur`. La clé primaire est aussi une clé étrangère vers la table mère.

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_utilisateur` | BIGINT UNSIGNED | Non | PK et FK → `utilisateur.id_utilisateur` |
| `adresse` | VARCHAR(255) | Oui | Adresse |
| `points` | INT UNSIGNED | Non | DEFAULT 0 |
| `rayon_notification` | DECIMAL(8,2) | Non | CHECK >= 0 |
| `notifications_in_app` | BOOLEAN | Non | DEFAULT TRUE |
| `notifications_email` | BOOLEAN | Non | DEFAULT FALSE |
| `notifications_sms` | BOOLEAN | Non | DEFAULT FALSE |

### 3.5 `employe`

Spécialisation de `utilisateur`, commune à Agent et Administrateur.

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_utilisateur` | BIGINT UNSIGNED | Non | PK et FK → `utilisateur.id_utilisateur` |
| `matricule` | VARCHAR(50) | Non | UNIQUE |
| `fonction` | VARCHAR(100) | Non | Fonction |
| `date_recrutement` | DATE | Non | Date de recrutement |
| `id_service` | BIGINT UNSIGNED | Oui | FK → `service.id_service` |
| `type_employe` | VARCHAR(20) | Non | CHECK : AGENT ou ADMINISTRATEUR |

CHECK : si `type_employe = 'AGENT'`, alors `id_service` doit être NOT NULL. Un Administrateur peut ne pas être rattaché à un Service.

### 3.6 `agent`

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_employe` | BIGINT UNSIGNED | Non | PK et FK → `employe.id_utilisateur` |

### 3.7 `administrateur`

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_employe` | BIGINT UNSIGNED | Non | PK et FK → `employe.id_utilisateur` |

Le prototype prévoit un Administrateur central. La règle « un seul Administrateur central » relève de la configuration et du Service Layer ; elle ne doit pas être confondue avec la relation d'héritage.

**Intégrité de l'héritage :** le discriminant `type_employe` ne garantit pas, à lui seul, qu'une ligne existe dans exactement une table enfant. Le mécanisme retenu pour le compte applicatif est :
1. création de la ligne `employe` et de sa ligne enfant dans une seule transaction contrôlée par une procédure stockée ;
2. triggers de validation sur les tables `agent` et `administrateur`, vérifiant le type correspondant dans `employe` ;
3. interdiction pour le compte applicatif d'effectuer directement INSERT/UPDATE/DELETE sur ces tables ; il utilise la procédure autorisée ;
4. changement de type interdit par le chemin ordinaire ; une opération administrative dédiée doit gérer atomiquement le déplacement du sous-type.

Cette garantie concerne le compte applicatif soumis aux permissions prévues. Un compte DBA disposant de privilèges supérieurs peut toujours contourner les procédures.

### 3.8 `competence_service`

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_competence` | BIGINT UNSIGNED | Non | PK, AUTO_INCREMENT |
| `id_service` | BIGINT UNSIGNED | Non | FK → `service.id_service` |
| `type_probleme` | VARCHAR(40) | Non | Valeur de TypeProbleme |
| `description` | TEXT | Oui | Description |

UNIQUE (`id_service`, `type_probleme`) : un Service ne déclare pas deux fois la même compétence.

### 3.9 `service_zone`

Table d'association M:N entre Service et ZoneGeographique.

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_service` | BIGINT UNSIGNED | Non | PK composite, FK → `service.id_service` |
| `id_zone` | BIGINT UNSIGNED | Non | PK composite, FK → `zone_geographique.id_zone` |

PK (`id_service`, `id_zone`). Une suppression en cascade peut être autorisée uniquement sur les lignes d'association si la politique de suppression des référentiels le permet.

### 3.10 `signalement`

Table centrale du système.

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_signalement` | BIGINT UNSIGNED | Non | PK, AUTO_INCREMENT |
| `id_operation` | CHAR(36) | Non | UNIQUE, identifiant d'idempotence (UUID textuel) |
| `reference` | VARCHAR(50) | Non | UNIQUE, référence publique |
| `id_citoyen_lie` | BIGINT UNSIGNED | Oui | FK → `citoyen.id_utilisateur` |
| `id_zone` | BIGINT UNSIGNED | Non | FK → `zone_geographique.id_zone` |
| `id_signalement_original` | BIGINT UNSIGNED | Oui | FK auto-référente vers `signalement.id_signalement` |
| `code_suivi_hash` | CHAR(64) | Oui | Hash SHA-256 hexadécimal uniquement |
| `titre` | VARCHAR(150) | Non | Titre |
| `description` | TEXT | Non | Description du problème |
| `date_creation` | DATETIME | Non | Date de création |
| `date_modification` | DATETIME | Non | Date de dernière modification |
| `date_decision` | DATETIME | Oui | Date de décision |
| `type_probleme` | VARCHAR(40) | Non | TypeProbleme |
| `priorite_suggeree` | VARCHAR(20) | Non | CHECK selon Priorite |
| `priorite` | VARCHAR(20) | Oui | Priorité finale décidée |
| `statut` | VARCHAR(40) | Non | CHECK selon StatutSignalement |
| `latitude` | DECIMAL(10,7) | Non | CHECK entre -90 et 90 |
| `longitude` | DECIMAL(10,7) | Non | CHECK entre -180 et 180 |
| `adresse` | VARCHAR(255) | Oui | Adresse lisible |
| `cree_anonymement` | BOOLEAN | Non | DEFAULT FALSE |

Règles :
- chaque Signalement possède exactement une ZoneGeographique ;
- `id_citoyen_lie` est nullable. Un Signalement créé anonymement peut être lié plus tard à un Citoyen ; `cree_anonymement` reste TRUE pour conserver le mode de création d'origine ;
- `id_signalement_original` est renseigné pour un Signalement au statut DOUBLON ;
- CHECK : statut DOUBLON si et seulement si `id_signalement_original` est renseigné ; interdiction de l'auto-référence ;
- les chaînes de doublons (un doublon qui référence lui-même un autre doublon) sont interdites par le Service Layer ou un mécanisme dédié ;
- le code de suivi est généré aléatoirement par un CSPRNG, indépendamment de `id_operation`. Seul son hash normalisé est stocké ; le code en clair n'est jamais persisté ;
- les transitions de statut sont autorisées par le Service Layer et doivent être atomiques avec l'insertion dans `historique_statut`.

### 3.11 `reponse_questionnaire`

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_reponse` | BIGINT UNSIGNED | Non | PK, AUTO_INCREMENT |
| `id_signalement` | BIGINT UNSIGNED | Non | FK → `signalement.id_signalement` |
| `code_question` | VARCHAR(100) | Non | Code stable de la question |
| `valeur_reponse` | TEXT | Non | Valeur ou réponse sérialisée |
| `date_reponse` | DATETIME | Non | Date de réponse |

UNIQUE (`id_signalement`, `code_question`) : une réponse par code de question et par Signalement, sous l'hypothèse que les réponses multiples à choix sont sérialisées dans une même valeur.

Le service Questionnaire charge une seule fois la définition active et utilise cette même définition pour valider les réponses et calculer `priorite_suggeree`. La priorité finale `priorite` reste distincte et peut être décidée par l'Administrateur.

### 3.12 `historique_statut`

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_historique` | BIGINT UNSIGNED | Non | PK, AUTO_INCREMENT |
| `id_signalement` | BIGINT UNSIGNED | Non | FK → `signalement.id_signalement` |
| `id_utilisateur` | BIGINT UNSIGNED | Oui | FK → `utilisateur.id_utilisateur` |
| `ancien_statut` | VARCHAR(40) | Oui | NULL pour l'historique initial |
| `nouveau_statut` | VARCHAR(40) | Non | Nouveau statut |
| `date_modification` | DATETIME | Non | Date du changement |
| `commentaire` | TEXT | Oui | Commentaire éventuel |

Chaque Signalement possède au moins une ligne d'historique. La ligne initiale est créée dans la même transaction que le Signalement :
- `ancien_statut = NULL` ;
- `nouveau_statut = 'EN_ATTENTE_VALIDATION'` ;
- date égale à la date de création du Signalement ;
- acteur égal au Citoyen authentifié, ou NULL en cas de création anonyme.

La cardinalité minimale 1 est garantie par le workflow transactionnel, pas par une simple FK.

### 3.13 `commentaire`

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_commentaire` | BIGINT UNSIGNED | Non | PK, AUTO_INCREMENT |
| `id_signalement` | BIGINT UNSIGNED | Non | FK → `signalement.id_signalement` |
| `id_utilisateur` | BIGINT UNSIGNED | Non | FK → `utilisateur.id_utilisateur` |
| `contenu` | TEXT | Non | Contenu |
| `date_creation` | DATETIME | Non | Date de création |
| `date_modification` | DATETIME | Oui | NULL tant que non modifié |

Chaque Commentaire appartient à un seul Signalement et possède exactement un auteur Utilisateur.

### 3.14 `confirmation`

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_confirmation` | BIGINT UNSIGNED | Non | PK, AUTO_INCREMENT |
| `id_signalement` | BIGINT UNSIGNED | Non | FK → `signalement.id_signalement` |
| `id_citoyen` | BIGINT UNSIGNED | Non | FK → `citoyen.id_utilisateur` |
| `date_confirmation` | DATETIME | Non | Date de confirmation |
| `commentaire` | TEXT | Oui | Commentaire éventuel |
| `active` | BOOLEAN | Non | DEFAULT TRUE |
| `id_citoyen_actif` | BIGINT UNSIGNED | Oui | Colonne générée STORED |

Colonne générée :
```sql
id_citoyen_actif BIGINT UNSIGNED
GENERATED ALWAYS AS (
  CASE WHEN active = TRUE THEN id_citoyen ELSE NULL END
) STORED
```

UNIQUE (`id_signalement`, `id_citoyen_actif`) : un Citoyen ne peut avoir qu'une Confirmation active par Signalement. Les confirmations inactives restent conservées comme historique.

### 3.15 `contestation`

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_contestation` | BIGINT UNSIGNED | Non | PK, AUTO_INCREMENT |
| `id_signalement` | BIGINT UNSIGNED | Non | FK → `signalement.id_signalement` |
| `id_citoyen` | BIGINT UNSIGNED | Non | FK → `citoyen.id_utilisateur` |
| `motif` | TEXT | Non | Motif de contestation |
| `date_creation` | DATETIME | Non | Date de création |
| `statut_contestation` | VARCHAR(20) | Non | CHECK : EN_ATTENTE, ACCEPTEE, REJETEE |
| `decision_admin` | TEXT | Oui | Texte de décision conformément à la sémantique métier |
| `id_administrateur_decision` | BIGINT UNSIGNED | Oui | FK → `administrateur.id_employe` |
| `date_decision` | DATETIME | Oui | Date de décision |
| `id_citoyen_en_attente` | BIGINT UNSIGNED | Oui | Colonne générée STORED |

Colonne générée :
```sql
id_citoyen_en_attente BIGINT UNSIGNED
GENERATED ALWAYS AS (
  CASE WHEN statut_contestation = 'EN_ATTENTE'
       THEN id_citoyen ELSE NULL END
) STORED
```

UNIQUE (`id_signalement`, `id_citoyen_en_attente`) : une seule contestation en attente par Citoyen et Signalement. Les contestations décidées restent dans l'historique.

Règles :
- une contestation n'est recevable qu'après la résolution du Signalement ;
- tant qu'elle est EN_ATTENTE, `decision_admin`, `id_administrateur_decision` et `date_decision` sont NULL ;
- après décision, l'identité de l'Administrateur et la date sont renseignées ;
- l'acceptation suit `RESOLU → VALIDE → AFFECTE_AU_SERVICE_COMPETENT` ;
- aucun statut `REOUVERT` n'est ajouté ;
- l'ancienne Affectation est clôturée avant la nouvelle ;
- décision, transition de statut et insertion dans l'historique sont atomiques.

**Note de correspondance UML :** `decision_admin` représente le texte de décision. `id_administrateur_decision` est une colonne technique supplémentaire pour conserver l'identité de l'acteur et sa FK.

### 3.16 `piece_jointe`

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_piece_jointe` | BIGINT UNSIGNED | Non | PK, AUTO_INCREMENT |
| `id_signalement` | BIGINT UNSIGNED | Non | FK simple → `signalement.id_signalement` |
| `id_intervention` | BIGINT UNSIGNED | Oui | FK composite avec `id_signalement` |
| `id_auteur` | BIGINT UNSIGNED | Oui | FK → `utilisateur.id_utilisateur` |
| `nom_fichier` | VARCHAR(255) | Non | Nom original |
| `chemin_fichier` | VARCHAR(500) | Non | Chemin privé |
| `type_fichier` | VARCHAR(20) | Non | CHECK : IMAGE ou DOCUMENT |
| `date_ajout` | DATETIME | Non | Date d'ajout |
| `description` | TEXT | Oui | Description |
| `categorie_piece_jointe` | VARCHAR(30) | Non | AVANT_INTERVENTION, APRES_INTERVENTION ou AUTRE |

Contraintes :
- FK simple `id_signalement → signalement` toujours présente ;
- FK composite (`id_intervention`, `id_signalement`) → `intervention`(`id_intervention`, `id_signalement`) ;
- CHECK : APRES_INTERVENTION exige `id_intervention IS NOT NULL` ; AVANT_INTERVENTION et AUTRE exigent `id_intervention IS NULL` ;
- chaque pièce jointe appartient à exactement un Signalement et à zéro ou une Intervention ;
- une pièce APRES_INTERVENTION doit pointer vers une Intervention du même Signalement.

Les fichiers restent dans le stockage privé. La base ne stocke que leurs métadonnées et leur chemin. Pas de suppression en cascade des pièces jointes.

### 3.17 `affectation`

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_affectation` | BIGINT UNSIGNED | Non | PK, AUTO_INCREMENT |
| `id_signalement` | BIGINT UNSIGNED | Non | FK → `signalement.id_signalement` |
| `id_service` | BIGINT UNSIGNED | Non | FK → `service.id_service` |
| `id_administrateur` | BIGINT UNSIGNED | Non | FK → `administrateur.id_employe` |
| `date_affectation` | DATETIME | Non | Date d'affectation |
| `date_fin` | DATETIME | Oui | NULL si active |
| `commentaire` | TEXT | Oui | Commentaire |
| `id_signalement_actif` | BIGINT UNSIGNED | Oui | Colonne générée STORED |

Colonne générée :
```sql
id_signalement_actif BIGINT UNSIGNED
GENERATED ALWAYS AS (
  CASE WHEN date_fin IS NULL THEN id_signalement ELSE NULL END
) STORED
```

Index :
- UNIQUE (`id_signalement_actif`) : au plus une Affectation active par Signalement ;
- UNIQUE (`id_affectation`, `id_signalement`) : clé candidate requise par la FK composite d'Intervention.

CHECK : `date_fin IS NULL OR date_fin >= date_affectation`.

Règles métier :
- le Service doit être actif ;
- il doit posséder la compétence correspondant au TypeProbleme ;
- il doit couvrir la Zone du Signalement ;
- l'Affectation est créée par un Administrateur ;
- lors d'un transfert ou d'une contestation acceptée, l'Affectation précédente est clôturée avant la création de la nouvelle.

### 3.18 `intervention`

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_intervention` | BIGINT UNSIGNED | Non | PK, AUTO_INCREMENT |
| `id_affectation` | BIGINT UNSIGNED | Non | Première partie de la FK composite vers Affectation |
| `id_signalement` | BIGINT UNSIGNED | Non | Deuxième partie de la FK composite vers Affectation |
| `id_agent_responsable` | BIGINT UNSIGNED | Oui | FK → `agent.id_employe` |
| `date_programmation` | DATETIME | Non | Date/heure programmée |
| `date_debut` | DATETIME | Oui | Début effectif |
| `date_fin` | DATETIME | Oui | Fin effective |
| `date_annulation` | DATETIME | Oui | Date d'annulation |
| `motif_annulation` | TEXT | Oui | Motif d'annulation |
| `duree_estimee` | INT UNSIGNED | Non | CHECK > 0 |
| `nom_equipe` | VARCHAR(120) | Non | Équipe |
| `statut` | VARCHAR(20) | Non | CHECK selon StatutIntervention |
| `description_travaux` | TEXT | Oui | Obligatoire à la fin ; obligatoire aussi si annulation après démarrage |
| `observation` | TEXT | Oui | Facultatif |

Clés :
- FK composite (`id_affectation`, `id_signalement`) → `affectation`(`id_affectation`, `id_signalement`) ;
- UNIQUE (`id_intervention`, `id_signalement`) pour les FK composites de PieceJointe et Notification ;
- FK nullable `id_agent_responsable → agent.id_employe`.

Le couple `id_affectation` / `id_signalement` est volontairement redondant : il permet à MySQL de garantir qu'une Intervention est rattachée au Signalement correspondant à son Affectation.

#### Contraintes de cohérence de l'état courant

| Statut | Début | Fin | Annulation | Travaux |
|---|---|---|---|---|
| PLANIFIEE | NULL | NULL | NULL | Facultatif |
| REPORTEE | NULL | NULL | NULL | Facultatif |
| EN_COURS | Obligatoire | NULL | NULL | Facultatif |
| TERMINEE | Obligatoire | Obligatoire | NULL | Obligatoire, non vide |
| ANNULEE | NULL ou obligatoire | NULL | Obligatoire | Obligatoire si démarrée |

CHECKs de référence :
- `duree_estimee > 0` ;
- `date_fin IS NULL OR (date_debut IS NOT NULL AND date_fin >= date_debut)` ;
- `date_annulation IS NULL OR (motif_annulation IS NOT NULL AND CHAR_LENGTH(TRIM(motif_annulation)) > 0)` ;
- l'état courant doit respecter le tableau ci-dessus ;
- `date_annulation` ne peut pas précéder `COALESCE(date_debut, date_programmation)`.

Les CHECKs valident l'état d'une ligne. Ils ne peuvent pas, à eux seuls, garantir qu'une transition respecte l'état précédent. Le Service `InterventionService` contrôle les transitions :
- PLANIFIEE ou REPORTEE peuvent démarrer ;
- TERMINEE et ANNULEE ne peuvent pas redémarrer ;
- un report conserve le même identifiant d'Intervention ;
- une nouvelle programmation après annulation crée une nouvelle Intervention ;
- si une Intervention démarrée est annulée, les travaux partiels sont enregistrés avant l'annulation ;
- la responsabilité de l'Agent, lorsqu'il est renseigné, doit correspondre au Service de l'Affectation au moment de son attribution.

#### Agrégation du statut Signalement

Après une modification d'Intervention, le Service synchronise le statut du Signalement :
1. s'il existe une Intervention EN_COURS : `EN_COURS_INTERVENTION` ;
2. sinon, s'il existe une Intervention PLANIFIEE ou REPORTEE : `INTERVENTION_PROGRAMMEE` ;
3. sinon, si l'Affectation est encore active : `AFFECTE_AU_SERVICE_COMPETENT`.

La fin d'une Intervention ne résout jamais automatiquement le Signalement. La résolution reste une décision séparée de l'Administrateur.

### 3.19 `notification`

| Colonne | Type | Null | Contraintes / description |
|---|---|---:|---|
| `id_notification` | BIGINT UNSIGNED | Non | PK, AUTO_INCREMENT |
| `id_utilisateur` | BIGINT UNSIGNED | Non | FK → `utilisateur.id_utilisateur`, destinataire obligatoire |
| `id_signalement` | BIGINT UNSIGNED | Oui | FK simple → `signalement.id_signalement` |
| `id_intervention` | BIGINT UNSIGNED | Oui | FK composite avec `id_signalement` |
| `titre` | VARCHAR(150) | Non | Titre |
| `contenu` | TEXT | Non | Contenu |
| `date_creation` | DATETIME | Non | Création |
| `date_envoi` | DATETIME | Oui | Envoi |
| `date_lecture` | DATETIME | Oui | Lecture |
| `type` | VARCHAR(30) | Non | Type de notification |
| `canal` | VARCHAR(20) | Non | APPLICATION, EMAIL, SMS |
| `statut_envoi` | VARCHAR(20) | Non | EN_ATTENTE, ENVOYEE, ECHEC |

Types de notification proposés selon les événements du modèle : VALIDATION, REJET, AFFECTATION, PROGRAMMATION, CHANGEMENT_STATUT, RESOLUTION, RAPPEL, PROXIMITE, CONTESTATION. La liste doit être alignée avec l'énumération réellement définie dans le modèle source avant DDL.

Contraintes :
- un destinataire Utilisateur est obligatoire ;
- Signalement et Intervention sont facultatifs ;
- CHECK : si `id_intervention` est renseigné, `id_signalement` doit l'être aussi ;
- FK simple `id_signalement → signalement` ;
- FK composite (`id_intervention`, `id_signalement`) → `intervention`(`id_intervention`, `id_signalement`) ;
- si les deux références sont renseignées, elles doivent désigner le même Signalement ;
- les notifications sont conservées comme historique et ne sont pas supprimées en cascade.

---

## 4. Relations et cardinalités

| Relation | Cardinalité / règle |
|---|---|
| Utilisateur — Citoyen | Un Citoyen correspond à un Utilisateur ; un Utilisateur peut avoir au plus le sous-type Citoyen |
| Utilisateur — Employe | Un Employe correspond à un Utilisateur ; un Utilisateur peut avoir au plus le sous-type Employe |
| Employe — Agent | Un Agent correspond à un Employe |
| Employe — Administrateur | Un Administrateur correspond à un Employe |
| Service — Employe | Un Employe appartient à zéro ou un Service ; un Agent doit appartenir à exactement un Service ; Administrateur peut être sans Service |
| Service — CompetenceService | Un Service possède zéro à plusieurs compétences ; chaque compétence appartient à un Service |
| Service — ZoneGeographique | M:N via `service_zone` |
| ZoneGeographique — ZoneGeographique | Un parent facultatif ; plusieurs enfants possibles |
| ZoneGeographique — Signalement | Une Zone contient zéro à plusieurs Signalements ; chaque Signalement a exactement une Zone |
| Citoyen — Signalement lié | Un Citoyen peut être lié à zéro ou plusieurs Signalements ; un Signalement a zéro ou un Citoyen lié |
| Signalement — Signalement original | Un doublon référence zéro ou un original ; un original peut avoir plusieurs doublons ; pas d'auto-référence ni de chaîne |
| Signalement — ReponseQuestionnaire | Un Signalement possède une ou plusieurs réponses selon le questionnaire actif |
| Signalement — HistoriqueStatut | Un Signalement possède au moins l'historique initial |
| Signalement — Commentaire | Un Signalement possède zéro à plusieurs commentaires ; chaque commentaire a un auteur Utilisateur |
| Signalement — Confirmation | Un Signalement possède zéro à plusieurs confirmations ; chaque confirmation a un Citoyen |
| Signalement — Contestation | Un Signalement possède zéro à plusieurs contestations ; chaque contestation a un Citoyen |
| Signalement — PieceJointe | Un Signalement possède zéro à plusieurs pièces jointes |
| Intervention — PieceJointe | Une pièce jointe est liée à zéro ou une Intervention ; obligatoire pour APRES_INTERVENTION |
| Signalement — Affectation | Un Signalement possède zéro à plusieurs Affectations historiques, mais au plus une active |
| Service — Affectation | Un Service possède zéro à plusieurs Affectations |
| Administrateur — Affectation | Un Administrateur crée zéro à plusieurs Affectations ; chaque Affectation a un Administrateur créateur |
| Affectation — Intervention | Une Affectation possède zéro à plusieurs Interventions ; chaque Intervention appartient à une Affectation |
| Agent — Intervention | Un Agent peut être responsable de plusieurs Interventions ; une Intervention a zéro ou un Agent responsable |
| Utilisateur — Notification | Un Utilisateur reçoit zéro à plusieurs notifications ; chaque notification a un destinataire |
| Signalement — Notification | Un Signalement peut être référencé par zéro à plusieurs notifications |
| Intervention — Notification | Une Intervention peut être référencée par zéro à plusieurs notifications |

---

## 5. Contraintes d'intégrité transversales

### 5.1 Unicité conditionnelle sous MySQL

MySQL ne propose pas les index partiels de PostgreSQL sous la même syntaxe. Le modèle utilise des colonnes générées nullable et des index UNIQUE :

| Table | Colonne générée | Index UNIQUE | Garantie |
|---|---|---|---|
| confirmation | `id_citoyen_actif` | (`id_signalement`, `id_citoyen_actif`) | Une confirmation active par Citoyen et Signalement |
| contestation | `id_citoyen_en_attente` | (`id_signalement`, `id_citoyen_en_attente`) | Une contestation en attente par Citoyen et Signalement |
| affectation | `id_signalement_actif` | (`id_signalement_actif`) | Une affectation active par Signalement |

Lorsque la ligne n'est plus active ou en attente, la colonne générée renvoie NULL. Les index UNIQUE MySQL permettent plusieurs NULL, ce qui conserve les lignes historiques.

### 5.2 Clés composites

Les clés et index suivants sont requis :

1. `affectation` : UNIQUE (`id_affectation`, `id_signalement`) ;
2. `intervention` : FK (`id_affectation`, `id_signalement`) vers Affectation et UNIQUE (`id_intervention`, `id_signalement`) ;
3. `piece_jointe` : FK (`id_intervention`, `id_signalement`) vers Intervention, plus FK simple vers Signalement ;
4. `notification` : même FK composite vers Intervention, plus FK simple vers Signalement.

Dans une FK composite dont une composante est NULL, MySQL ne demande pas de ligne référencée pour cette référence composite. Les CHECKs précisent les combinaisons autorisées et la FK simple garantit séparément le Signalement.

### 5.3 Suppression et mise à jour

- Les identifiants métier/historiques référencés utilisent en principe RESTRICT/NO ACTION.
- Ne pas supprimer en cascade les Signalements, historiques, contestations, interventions, pièces jointes ou notifications.
- Une suppression en cascade peut être envisagée uniquement pour les lignes de jonction `service_zone`, si la politique de gestion des référentiels l'autorise.
- Les changements de PK ne sont pas prévus ; les identifiants sont stables.

---

## 6. Règles métier à appliquer dans le Service Layer

Les contraintes SQL ne suffisent pas pour les règles qui nécessitent plusieurs lignes, l'identité authentifiée, l'état précédent ou une coordination avec le stockage de fichiers.

1. **Authentification et création :** le Citoyen lié est dérivé du contexte d'authentification serveur, jamais d'un `citizenId` librement fourni par le client.
2. **Idempotence :** contrôler `id_operation` avant la validation générale d'une nouvelle opération ; en cas de rejeu, vérifier l'identité/droits du demandeur et retourner le résultat antérieur.
3. **Historique initial :** créer Signalement et premier HistoriqueStatut dans la même transaction.
4. **Questionnaire :** charger la définition active une seule fois ; valider les réponses et calculer la priorité suggérée avec cette même définition.
5. **Zone :** déterminer la zone depuis les coordonnées et les limites administratives, avec fallback manuel validé.
6. **Doublons :** interdire auto-référence et chaînes de doublons ; un Signalement DOUBLON référence exactement un original.
7. **Affectation :** vérifier Service actif, compétence TypeProbleme, couverture de Zone et unicité de l'Affectation active.
8. **Agent responsable :** vérifier son appartenance au Service de l'Affectation au moment de l'attribution.
9. **Intervention :** appliquer les transitions autorisées et synchroniser le statut du Signalement selon les règles d'agrégation.
10. **Résolution :** seule une décision séparée de l'Administrateur peut mettre le Signalement à RESOLU ; une Intervention terminée ne le fait pas automatiquement.
11. **Contestation :** accepter selon le flux RESOLU → VALIDE → AFFECTE_AU_SERVICE_COMPETENT ; fermer l'ancienne Affectation avant d'en créer une nouvelle ; transaction atomique avec l'historique.
12. **Pièces jointes et stockage privé :** tenir compte des verrous, manifestes et opérations de nettoyage ; ne supprimer les fichiers temporaires que lorsque le nettoyage est confirmé. Si l'état est incertain, conserver les éléments nécessaires à la réconciliation.
13. **Notifications :** chaque notification a exactement un destinataire ; vérifier la cohérence Signalement/Intervention.
14. **Autorisations :** contrôler côté backend les droits de modification, suppression, transition de statut et accès aux pièces jointes.

---

## 7. Ordre recommandé de création SQL

L'ordre respecte les dépendances FK et permet les auto-références :

1. `utilisateur`
2. `service`
3. `zone_geographique`
4. `citoyen`
5. `employe`
6. `agent`
7. `administrateur`
8. `competence_service`
9. `service_zone`
10. `signalement`
11. `reponse_questionnaire`
12. `historique_statut`
13. `commentaire`
14. `confirmation`
15. `contestation`
16. `affectation`
17. `intervention`
18. `piece_jointe`
19. `notification`

Les triggers et procédures d'intégrité de l'héritage Employe sont créés après les tables concernées. Les contraintes qui dépendent de tables déjà créées sont ajoutées au moment approprié.

---

## 8. Points à vérifier lors de la génération et des tests DDL

Le présent document est un modèle de référence, pas un résultat d'exécution SQL. Avant de déclarer la base validée :

- reprendre les six libellés exacts de TypeProbleme depuis V14 ;
- vérifier les valeurs exactes des énumérations et attributs contre les sources UML ;
- fixer le SRID et les contraintes spatiales de `limites_geographiques` ;
- vérifier la syntaxe MySQL 8.4 des colonnes générées STORED et de leurs index UNIQUE ;
- tester les CHECKs d'Intervention avec chaque statut et les cas limites de dates ;
- tester les FK composites et les cas NULL de PieceJointe/Notification ;
- tester la procédure de création Employe, ses triggers, les permissions du compte applicatif et les rollbacks ;
- tester concurrence et transactions pour l'Affectation active, confirmations et contestations en attente ;
- vérifier les contraintes qui ne peuvent pas être exprimées par un simple CHECK et les appliquer dans les Services.

### Scénarios minimaux de test

1. Deux Affectations actives pour un même Signalement : la deuxième doit échouer.
2. Deux confirmations actives du même Citoyen sur le même Signalement : la deuxième doit échouer.
3. Deux contestations EN_ATTENTE du même Citoyen sur le même Signalement : la deuxième doit échouer.
4. Pièce APRES_INTERVENTION liée à une Intervention d'un autre Signalement : doit échouer.
5. Notification avec Intervention mais sans Signalement : doit échouer.
6. Intervention TERMINEE sans date_fin ou sans description_travaux : doit échouer.
7. Intervention EN_COURS sans date_debut : doit échouer.
8. Employe AGENT créé sans ligne Agent via le compte applicatif : doit être impossible.
9. Employe AGENT inséré dans Administrateur : doit échouer.
10. Échec de création du sous-type : la ligne Employe doit être rollbackée.
11. Historique initial absent après création d'un Signalement : le workflow transactionnel doit rollbacker.
12. Contestation acceptée : décision, historique, clôture de l'ancienne Affectation et nouvelle Affectation doivent être atomiques.

---

## 9. Statut du travail

| Élément | Statut |
|---|---|
| Inventaire des 19 tables | Documenté |
| Attributs et types proposés | Documentés |
| PK et FK | Définies |
| Relations et cardinalités | Documentées |
| Contraintes UNIQUE / CHECK | Spécifiées |
| Colonnes générées et unicités conditionnelles | Spécifiées |
| Clés étrangères composites | Spécifiées |
| Règles métier Service Layer | Documentées |
| Ordre de création | Défini |
| Script SQL DDL | Non généré dans ce document |
| Exécution sur MySQL 8.4 | Non effectuée |
| Tests d'intégrité | À effectuer |

**Conclusion :** la modélisation relationnelle de CiviTrack est documentée comme base de travail pour le DDL. La validation d'exécution ne sera acquise qu'après génération du script, exécution sur MySQL 8.4 et réussite des scénarios de test.
