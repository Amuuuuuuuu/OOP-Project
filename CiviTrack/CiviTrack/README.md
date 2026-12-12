# CiviTrack – Projet Java pour VS Code

## Organisation
- `src/model/` : classe principale.
- `src/model/enums/` : énumérations.
- `src/model/geographie/` : classes géographiques.
- `src/model/interfaces/` : interfaces.
- `src/model/intervention/` : interventions et affectations.
- `src/model/notification/` : notifications.
- `src/model/signalement/` : signalements et éléments associés.
- `src/model/utilisateur/` : utilisateurs.

## Ouvrir le projet
Ouvrir directement ce dossier dans VS Code et installer l’extension **Extension Pack for Java**.

## Compiler
Dans un terminal ouvert à la racine du projet :

```bash
 javac -d bin $(find src -name "*.java")
```

Sous Windows PowerShell, la tâche `Ctrl+Shift+B` compile le projet.

## Exécuter
Lancer `model.Main` depuis VS Code ou utiliser :

```bash
 java -cp bin model.Main
```

## À propos de « is never used »
Ce message est un avertissement de l’éditeur, pas une erreur de compilation. Les classes du dossier `model` décrivent les données et les opérations métier ; plusieurs getters, setters et méthodes seront appelés par les futurs contrôleurs et services. Il ne faut pas supprimer ces méthodes simplement parce que `Main` ne les appelle pas encore. Les imports inutilisés ont été retirés et `Main` contient un petit exemple réel d’utilisation du modèle.

Les commentaires sont en français et expliquent le rôle des classes et des principales opérations métier. Les accesseurs simples restent sans commentaires répétitifs.


## Vérification de conformité aux diagrammes V13/V14/V12

Le modèle comprend les entités et relations principales du diagramme de classes. Les réponses au questionnaire, la priorité suggérée, la référence au signalement original et les données d'annulation/report d'une intervention sont représentées.

Le type `idOperation` reste `String` dans le modèle Java pour éviter d'introduire une API UUID non étudiée dans le cours ; il peut contenir la représentation textuelle d'un UUID généré par la couche de contrôle. Le code de suivi doit être stocké sous forme d'empreinte côté serveur, jamais en clair.

Ce dossier est le modèle objet, pas l'application complète décrite par les diagrammes de séquence et de cas d'utilisation. Les services métier (QuestionnaireService, InterventionService, ZoneGeographiqueService, NotificationService), DAO/JDBC, authentification, transaction SQL, gestion durable des fichiers et intégrations Email/SMS/OSM restent à développer dans les couches prévues par l'architecture. Les règles nécessitant une transaction ou une autorisation doivent être contrôlées par ces services, pas uniquement par les classes modèle.

La géométrie administrative (`Geometry`) n'est pas implémentée ici car elle dépend d'une bibliothèque géospatiale externe non fournie dans le projet.

## Erreur « 'javac' n'est pas reconnu »
Le JDK n'est pas installé, ou son dossier `bin` n'est pas dans le PATH de Windows.
1. Installer un JDK (par exemple Temurin 21, https://adoptium.net) en activant « Add to PATH » et « Set JAVA_HOME ».
2. Fermer complètement VS Code puis le rouvrir.
3. Vérifier dans un terminal : `javac -version`.
4. Ouvrir le dossier `CiviTrack` (File > Open Folder), puis ouvrir `src/model/Main.java` et lancer.
