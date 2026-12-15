# CiviTrack — Plateforme de signalement et suivi de voirie

Application multi-interfaces reposant sur un backend Java (`CiviTrackHttpServer`), une base MySQL 8.4 (avec bascule locale H2 embarquée en développement), une application JavaFX hybride et une interface React/Vite servie derrière un proxy Express (`server.ts`).

## Prérequis

Installez et configurez les outils suivants avant de lancer le projet :

- **JDK 27** (64 bits) : requis. Le projet compile avec `maven.compiler.release=27`.
- **Apache Maven 3.9 ou supérieur** : version recommandée pour exécuter les commandes Maven.
- **MySQL Server 8.4** : recommandé pour utiliser la base de données partagée/configurée. Si MySQL n'est pas disponible, le backend peut basculer vers la base H2 locale d'évaluation.
- **Node.js et npm** : nécessaires uniquement pour lancer l'interface React/Vite.

Vérifier les installations :

```powershell
java -version
mvn -version
node -v
npm -v
```

Le projet utilise **JavaFX 26.0.2** (Controls, FXML et Web), configuré dans `pom.xml`.

## Vérification du port 8080 avant le démarrage

Le backend HTTP Java écoute par défaut sur le port **8080** (`CIVITRACK_HTTP_PORT`). Avant de lancer le backend ou l'application JavaFX, vérifiez qu'aucun autre processus n'utilise ce port :

```powershell
Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
```

Si la commande ne retourne aucun résultat, le port est libre.

Si un processus utilise déjà le port 8080, identifiez-le avec son PID :

```powershell
$pid8080 = (Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1).OwningProcess
if ($pid8080) { Get-Process -Id $pid8080 }
```

Si vous confirmez que ce processus peut être arrêté, libérez le port avec :

```powershell
$pid8080 = (Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1).OwningProcess
if ($pid8080) { Stop-Process -Id $pid8080 -Force } else { Write-Host "Le port 8080 est déjà libre." }
```

**Attention :** cette commande arrête de force le processus qui écoute sur le port 8080. Vérifiez son identité avant de l'exécuter.

Ne lancez pas simultanément `mvn exec:java` et `mvn javafx:run` : les deux modes démarrent le serveur HTTP embarqué et peuvent entrer en conflit sur le port 8080.

## Commandes Maven

Exécutez les commandes depuis la racine du projet, là où se trouve `pom.xml`.

### 1. Nettoyer et exécuter les tests

```bash
mvn clean test
```

### 2. Lancer le backend HTTP Java

```bash
mvn exec:java
```

Le plugin Exec est déjà configuré dans `pom.xml` pour lancer `tn.civitrack.backend.CiviTrackBackendMain`. Le backend écoute par défaut sur `http://127.0.0.1:8080`.

### 3. Lancer l'application JavaFX

```bash
mvn javafx:run
```

Cette commande lance `tn.civitrack.CiviTrackApplication`. L'application JavaFX démarre également le serveur HTTP embarqué.

Choisissez **un seul** des deux modes de démarrage ci-dessus selon l'interface que vous souhaitez utiliser.

## Architecture

- **Backend HTTP Java (autoritaire)** : `tn.civitrack.backend.CiviTrackBackendMain` écoute par défaut sur `http://127.0.0.1:8080` (`CIVITRACK_HTTP_PORT`).
- **Base de données** :
  - Schéma & jeu d'essai MySQL 8.4 : `Database/01_CiviTrack_Schema_MySQL.sql` et `Database/02_CiviTrack_Dev_Seed_MySQL.sql`.
  - Bascule locale H2 + amorçage idempotent : `H2DatabaseInitializer` et `DevelopmentSeeder` (`CIVITRACK_SEED=development`).
- **Pages runtime Web (JavaFX / WebView)** : `src/main/resources/web/pages/` connectées via `src/main/resources/web/js/civitrack-bridge-client.js` et `src/main/resources/web/js/civitrack-live-connector.js`.
- **Frontend React SPA + Proxy Express** : `server.ts` sert l'application React sur le port `3000` (`PORT`) et redirige l'ensemble des appels `/api/*` vers `CIVITRACK_API_URL` (`http://127.0.0.1:8080` par défaut).

## Démarrage du frontend React (optionnel)

Dans un autre terminal, à la racine du projet :

```bash
npm install
npm run dev
```

Ouvrir `http://localhost:3000`. Le backend Java doit être démarré séparément avec `mvn exec:java` avant d'utiliser le frontend React.

## Configuration (.env.example)

Copier `.env.example` vers `.env` (jamais suivi par Git) si besoin :
- `PORT=3000`
- `CIVITRACK_API_URL=http://127.0.0.1:8080`
- `CIVITRACK_HTTP_PORT=8080`
- `CIVITRACK_STORAGE_DIR=./private-storage`
- `CIVITRACK_SEED=development`

### Brevo SMTP (notifications e-mail transactionnelles)

Les e-mails transactionnels sont envoyés uniquement par le backend Java via STARTTLS sur le port `587`, après validation des transactions métier et dans le respect des préférences `notifications_email` de chaque utilisateur :
- `BREVO_SMTP_HOST=smtp-relay.brevo.com`
- `BREVO_SMTP_PORT=587`
- `BREVO_SMTP_LOGIN=` *(identifiant SMTP Brevo)*
- `BREVO_SMTP_KEY=` *(clé SMTP Brevo, jamais journalisée ni exposée côté frontend)*
- `BREVO_SENDER_EMAIL=` *(adresse d'expéditeur validée dans Brevo)*
- `BREVO_SENDER_NAME=CiviTrack`

Si la configuration SMTP est absente, les notifications dans l'application continuent de fonctionner normalement sans bloquer les opérations métier.

### Geoapify (géocodage backend uniquement)

La clé `GEOAPIFY_API_KEY` est utilisée exclusivement côté backend Java (`/api/geo/autocomplete`, `/api/geo/geocode`, `/api/geo/reverse`) afin d'enrichir la saisie d'adresse et le géocodage inverse tout en conservant le rendu Leaflet/OpenStreetMap et la hiérarchie `ZoneGeographique` :
- `GEOAPIFY_API_KEY=`

Si la clé est absente ou si le service est indisponible / limité, le formulaire bascule proprement en saisie manuelle de l'adresse et des coordonnées.

## Comptes de développement (données d'amorçage)

Lorsque `DevelopmentSeeder` ou `02_CiviTrack_Dev_Seed_MySQL.sql` est chargé :
- **Administrateur central** : `admin@civitrack.tn` / `admin123`
- **Agent Voirie** : `agent.voirie@civitrack.tn` / `agent123`
- **Agent Police Municipale** : `agent.police@civitrack.tn` / `agent123`
- **Agent Trottoirs** : `agent.trottoirs@civitrack.tn` / `agent123`
- **Citoyen** : `citoyen@civitrack.tn` / `citoyen123`
- **Suivi anonyme d'exemple (seed)** : `CT-2026-0003` / `ANON5TEST2CODE3VALID`

## Vérification

- Tests Java : `mvn clean test`
- Vérification TypeScript & build React : `npm run lint && npm run build`
