-- CiviTrack - Migration 03
-- Lie les métadonnées d'une pièce jointe à la tentative exacte du stockage privé.
-- NULL reste autorisé pour les lignes créées avant cette migration.
-- À tester sur une copie de développement avant toute application en production.

ALTER TABLE piece_jointe
    ADD COLUMN id_tentative_stockage CHAR(36)
        CHARACTER SET ascii COLLATE ascii_bin NULL
        COMMENT 'UUID de la tentative du manifeste de stockage privé';

CREATE INDEX idx_piece_jointe_tentative_stockage
    ON piece_jointe (id_tentative_stockage);
