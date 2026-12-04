-- ==================================================
-- DentalCare : Gestion des patients
-- Migration du dossier administratif
-- ==================================================

USE dentalProAuthDB;

-- Ajouter le numéro de passeport

ALTER TABLE patients
ADD COLUMN passeport VARCHAR(30) NULL
AFTER cin;

-- Ajouter le statut d'archivage

ALTER TABLE patients
ADD COLUMN archive BOOLEAN NOT NULL DEFAULT FALSE;

-- Garantir l'unicité du numéro de passeport

ALTER TABLE patients
ADD CONSTRAINT uk_patients_passeport
UNIQUE (passeport);

-- Optimiser la recherche des patients actifs et archivés

CREATE INDEX idx_patients_archive
ON patients (archive);

-- Vérifier la structure de la table

DESCRIBE patients;

-- Vérifier les patients actifs

SELECT *
FROM patients
WHERE archive = FALSE;

-- Vérifier les patients archivés

SELECT *
FROM patients
WHERE archive = TRUE;