-- CiviTrack - Migration 02
-- À exécuter une seule fois sur une base existante de test/développement.
-- Ne pas exécuter sur civitrack avant validation explicite et sauvegarde.

ALTER TABLE reponse_questionnaire
    ADD COLUMN version_definition VARCHAR(20) NULL
        COMMENT 'Version immuable du questionnaire utilisée';

-- Les anciennes réponses sont marquées comme historiques/non attribuées à une version.
-- La valeur 0.0.0 indique explicitement qu'elles précèdent le versionnement.
UPDATE reponse_questionnaire
   SET version_definition = '0.0.0'
 WHERE version_definition IS NULL;

ALTER TABLE reponse_questionnaire
    MODIFY COLUMN version_definition VARCHAR(20) NOT NULL
        COMMENT 'Version immuable du questionnaire utilisée';
