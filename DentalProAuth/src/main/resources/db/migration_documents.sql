USE dentalProAuthDB;

-- Appliquer apres schema.sql.
-- La table consultations est provisoire : a harmoniser avec le module de consultation.
-- Les tables des autres modules (rdv, paiements, charges) ne sont pas creees ici.

CREATE TABLE IF NOT EXISTS consultations (id BIGINT AUTO_INCREMENT PRIMARY KEY,dossier_id BIGINT NOT NULL,medecin_id BIGINT NOT NULL,date_consultation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,statut ENUM('BROUILLON','VALIDEE') NOT NULL DEFAULT 'BROUILLON',FOREIGN KEY(dossier_id) REFERENCES dossiers_medicaux(id_dossier),FOREIGN KEY(medecin_id) REFERENCES medecins(id_utilisateur)) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS medicaments (id BIGINT AUTO_INCREMENT PRIMARY KEY,nom VARCHAR(150) NOT NULL,dosage VARCHAR(100) NOT NULL,forme VARCHAR(100) NOT NULL,actif BOOLEAN NOT NULL DEFAULT TRUE,UNIQUE(nom,dosage,forme)) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ordonnances (id BIGINT AUTO_INCREMENT PRIMARY KEY,consultation_id BIGINT NOT NULL,statut ENUM('BROUILLON','EMISE') NOT NULL DEFAULT 'BROUILLON',date_emission DATETIME,FOREIGN KEY(consultation_id) REFERENCES consultations(id),CHECK((statut='BROUILLON' AND date_emission IS NULL) OR (statut='EMISE' AND date_emission IS NOT NULL))) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS prescriptions (id BIGINT AUTO_INCREMENT PRIMARY KEY,ordonnance_id BIGINT NOT NULL,medicament_id BIGINT NOT NULL,nom_snapshot VARCHAR(150) NOT NULL,quantite INT NOT NULL CHECK(quantite>0),frequence VARCHAR(150) NOT NULL,duree_jours INT NOT NULL CHECK(duree_jours>0),FOREIGN KEY(ordonnance_id) REFERENCES ordonnances(id),FOREIGN KEY(medicament_id) REFERENCES medicaments(id)) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS certificats (id BIGINT AUTO_INCREMENT PRIMARY KEY,consultation_id BIGINT NOT NULL,date_debut DATE NOT NULL,date_fin DATE NOT NULL,motif VARCHAR(500) NOT NULL,statut ENUM('BROUILLON','EMIS') NOT NULL DEFAULT 'BROUILLON',date_emission DATETIME,FOREIGN KEY(consultation_id) REFERENCES consultations(id),CHECK(date_fin>=date_debut),CHECK((statut='BROUILLON' AND date_emission IS NULL) OR (statut='EMIS' AND date_emission IS NOT NULL))) ENGINE=InnoDB;
