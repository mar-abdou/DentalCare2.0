-- =============================================================================
-- MODULE AGENDA : rendez-vous, indisponibilités et file d'attente
-- À exécuter APRÈS schema.sql (dépend de dossiers_medicaux et medecins).
-- =============================================================================
USE dentalProAuthDB;

DROP TABLE IF EXISTS rendez_vous;
DROP TABLE IF EXISTS indisponibilites;

-- Plage pendant laquelle un médecin n'est pas disponible (BF-16).
CREATE TABLE indisponibilites (
                                  id_indisponibilite BIGINT NOT NULL AUTO_INCREMENT,
                                  id_medecin         BIGINT NOT NULL,
                                  debut              DATETIME NOT NULL,
                                  fin                DATETIME NOT NULL,
                                  motif              VARCHAR(150),
                                  CONSTRAINT pk_indisponibilites PRIMARY KEY (id_indisponibilite),
                                  CONSTRAINT fk_indisponibilites_medecin FOREIGN KEY (id_medecin)
                                      REFERENCES medecins (id_utilisateur) ON DELETE CASCADE,
                                  CONSTRAINT chk_indisponibilites_plage CHECK (fin > debut)
);

-- Rendez-vous d'un dossier avec un médecin (BF-17 à BF-19).
-- heure_arrivee est NULL tant que le patient n'est pas arrivé :
-- la file d'attente est triée sur ce champ.
CREATE TABLE rendez_vous (
                             id_rdv         BIGINT NOT NULL AUTO_INCREMENT,
                             id_dossier     BIGINT NOT NULL,
                             id_medecin     BIGINT NOT NULL,
                             debut          DATETIME NOT NULL,
                             fin            DATETIME NOT NULL,
                             motif          VARCHAR(255),
                             statut         ENUM('PLANIFIE','CONFIRME','ARRIVE','EN_COURS',
                        'TERMINE','ANNULE','ABSENT') NOT NULL DEFAULT 'PLANIFIE',
                             heure_arrivee  DATETIME NULL,
                             CONSTRAINT pk_rendez_vous PRIMARY KEY (id_rdv),
                             CONSTRAINT fk_rdv_dossier FOREIGN KEY (id_dossier)
                                 REFERENCES dossiers_medicaux (id_dossier) ON DELETE CASCADE,
                             CONSTRAINT fk_rdv_medecin FOREIGN KEY (id_medecin)
                                 REFERENCES medecins (id_utilisateur),
                             CONSTRAINT chk_rdv_plage CHECK (fin > debut)
);

-- Index pour les deux requêtes les plus fréquentes :
-- agenda d'un médecin sur une période, et file d'attente du jour.
CREATE INDEX idx_rdv_medecin_debut ON rendez_vous (id_medecin, debut);
CREATE INDEX idx_rdv_statut_arrivee ON rendez_vous (statut, heure_arrivee);
CREATE INDEX idx_indispo_medecin_debut ON indisponibilites (id_medecin, debut);

-- Données fictives (dates relatives à aujourd'hui pour toujours avoir un agenda).
INSERT INTO rendez_vous (id_dossier, id_medecin, debut, fin, motif, statut, heure_arrivee)
SELECT d.id_dossier, 2,
    TIMESTAMP(CURDATE(), '09:00:00'), TIMESTAMP(CURDATE(), '09:30:00'),
    'Soin de carie', 'CONFIRME', NULL
FROM dossiers_medicaux d WHERE d.id_patient = 1;

INSERT INTO rendez_vous (id_dossier, id_medecin, debut, fin, motif, statut, heure_arrivee)
SELECT d.id_dossier, 2,
    TIMESTAMP(CURDATE(), '10:00:00'), TIMESTAMP(CURDATE(), '10:45:00'),
    'Traitement canalaire', 'ARRIVE', TIMESTAMP(CURDATE(), '09:50:00')
FROM dossiers_medicaux d WHERE d.id_patient = 2;

INSERT INTO rendez_vous (id_dossier, id_medecin, debut, fin, motif, statut, heure_arrivee)
SELECT d.id_dossier, 2,
    TIMESTAMP(CURDATE(), '11:00:00'), TIMESTAMP(CURDATE(), '11:30:00'),
    'Détartrage', 'ARRIVE', TIMESTAMP(CURDATE(), '10:40:00')
FROM dossiers_medicaux d WHERE d.id_patient = 4;

INSERT INTO indisponibilites (id_medecin, debut, fin, motif)
VALUES (2, TIMESTAMP(CURDATE(), '13:00:00'), TIMESTAMP(CURDATE(), '14:00:00'),
        'Pause déjeuner');