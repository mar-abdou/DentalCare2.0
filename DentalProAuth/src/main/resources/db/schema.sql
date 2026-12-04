-- Création de la base de données utilisée par l'application DentalPro.
CREATE SCHEMA IF NOT EXISTS dentalProAuthDB
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE dentalProAuthDB;

-- Suppression dans l'ordre inverse des dépendances de clés étrangères.
DROP TABLE IF EXISTS patient_antecedents;
DROP TABLE IF EXISTS medecins;
DROP TABLE IF EXISTS secretaires;
DROP TABLE IF EXISTS staff;
DROP TABLE IF EXISTS administrateurs;
DROP TABLE IF EXISTS antecedents;
DROP TABLE IF EXISTS dossiers_medicaux;
DROP TABLE IF EXISTS role_privileges;
DROP TABLE IF EXISTS utilisateur_roles;
DROP TABLE IF EXISTS privileges;
DROP TABLE IF EXISTS utilisateurs;
DROP TABLE IF EXISTS roles;
DROP TABLE IF EXISTS patients;

--
-- Structure SQL correspondant à la classe Patient.
-- La collection Patient.antecedents est persistée plus bas dans la table
-- d'association patient_antecedents et non dans une colonne de cette table.
--
CREATE TABLE IF NOT EXISTS patients (
    id_patient                 BIGINT NOT NULL AUTO_INCREMENT,
    nom                        VARCHAR(100) NOT NULL,
    prenom                     VARCHAR(100),
    age                        INT,
    date_naissance             DATE,
    sexe                       ENUM('Homme', 'Femme'),
    cin                        VARCHAR(30),
    telephone                  VARCHAR(30),
    email                      VARCHAR(190),
    adresse                    VARCHAR(255),
    profession                 VARCHAR(120),
    groupe_sanguin             ENUM(
        'A_POSITIF', 'A_NEGATIF',
        'B_POSITIF', 'B_NEGATIF',
        'AB_POSITIF', 'AB_NEGATIF',
        'O_POSITIF', 'O_NEGATIF',
        'INCONNU'
    ) NOT NULL DEFAULT 'INCONNU',
    mutuelle                   VARCHAR(150),
    numero_assurance           VARCHAR(100),
    contact_urgence_nom        VARCHAR(200),
    contact_urgence_telephone  VARCHAR(30),
    CONSTRAINT pk_patients PRIMARY KEY (id_patient),
    CONSTRAINT uk_patients_cin UNIQUE (cin),
    CONSTRAINT uk_patients_email UNIQUE (email),
    CONSTRAINT chk_patients_age CHECK (age IS NULL OR age BETWEEN 0 AND 130)
);

CREATE INDEX idx_patients_nom_prenom ON patients (nom, prenom);
CREATE INDEX idx_patients_telephone ON patients (telephone);

-- Patients de démonstration. Les noms et âges historiques de
-- VirtualDataBase sont conservés et les nouveaux champs sont complétés.
INSERT INTO patients (
    id_patient, nom, prenom, age, date_naissance, sexe, cin,
    telephone, email, adresse, profession, groupe_sanguin,
    mutuelle, numero_assurance,
    contact_urgence_nom, contact_urgence_telephone
)
VALUES
    (1, 'Alami', 'Sara', 20, '2006-04-12', 'Femme', 'PA001001',
     '0611000001', 'sara.alami@example.ma', '12 rue Al Massira, Casablanca',
     'Étudiante', 'A_POSITIF', 'CNSS', 'ASS-PAT-001',
     'Khadija Alami', '0621000001'),

    (2, 'Badri', 'Youssef', 22, '2004-02-18', 'Homme', 'PA001002',
     '0611000002', 'youssef.badri@example.ma', '8 avenue Mohammed V, Rabat',
     'Technicien informatique', 'O_POSITIF', 'CNSS', 'ASS-PAT-002',
     'Ahmed Badri', '0621000002'),

    (4, 'Kamil', 'Mehdi', 23, '2003-07-09', 'Homme', 'PA001004',
     '0611000004', 'mehdi.kamil@example.ma', '24 quartier Agdal, Rabat',
     'Ingénieur', 'B_POSITIF', 'CNOPS', 'ASS-PAT-004',
     'Nadia Kamil', '0621000004'),

    (5, 'Rokh', 'Zakaria', 18, '2008-01-27', 'Homme', 'PA001005',
     '0611000005', 'zakaria.rokh@example.ma', '5 boulevard Zerktouni, Casablanca',
     'Étudiant', 'AB_POSITIF', 'RAMED', 'ASS-PAT-005',
     'Samira Rokh', '0621000005'),

    (6, 'Hasani', 'Ilyas', 17, '2009-03-14', 'Homme', 'PA001006',
     '0611000006', 'ilyas.hasani@example.ma', '17 rue Ibn Sina, Mohammedia',
     'Lycéen', 'O_NEGATIF', 'CNSS', 'ASS-PAT-006',
     'Mustapha Hasani', '0621000006'),

    (7, 'El Yadini', 'Salma', 20, '2006-08-22', 'Femme', 'PA001007',
     '0611000007', 'salma.yadini@example.ma', '31 quartier Maarif, Casablanca',
     'Étudiante', 'A_NEGATIF', 'CNOPS', 'ASS-PAT-007',
     'Leïla Amine', '0621000007'),

    (8, 'El Ghali', 'Tanae', 30, '1996-05-05', 'Femme', 'PA001008',
     '0611000008', 'elghali.tanae@example.ma', '10 avenue Hassan II, Marrakech',
     'Comptable', 'B_NEGATIF', 'CNSS', 'ASS-PAT-008',
     'Aymane El Fassi', '0621000008'),

    (9, 'Ayman', 'Hamza', 26, '2000-09-11', 'Homme', 'PA001009',
     '0611000009', 'hamza.ayman@example.ma', '6 quartier Al Qods, Tanger',
     'Commercial', 'AB_NEGATIF', 'Assurance privée', 'ASS-PAT-009',
     'Meryem Ayman', '0621000009'),

    (10, 'El Midaoui', 'Btihal', 27, '1999-06-19', 'Femme', 'PA001010',
     '0611000010', 'midaoui.btihal@example.ma', '45 rue des FAR, Fès',
     'Enseignante', 'INCONNU', 'CNOPS', 'ASS-PAT-010',
     'Aziz El Ghali', '0621000010'),
    (11, 'Bennani', 'Nora', 34, '1992-02-04', 'Femme', 'PA001011',
     '0611000011', 'nora.bennani@example.ma', 'Hay Riad, Rabat', 'Architecte',
     'O_POSITIF', 'CNSS', 'ASS-PAT-011', 'Karim Bennani', '0621000011'),
    (12, 'Chraibi', 'Adil', 41, '1985-10-16', 'Homme', 'PA001012',
     '0611000012', 'adil.chraibi@example.ma', 'Palmier, Casablanca', 'Pharmacien',
     'A_POSITIF', 'CNOPS', 'ASS-PAT-012', 'Salma Chraibi', '0621000012'),
    (13, 'Fassi', 'Meryem', 29, '1997-01-23', 'Femme', 'PA001013',
     '0611000013', 'meryem.fassi@example.ma', 'Centre-ville, Meknès', 'Avocate',
     'B_POSITIF', 'Assurance privée', 'ASS-PAT-013', 'Othmane Fassi', '0621000013'),
    (14, 'Idrissi', 'Anas', 52, '1974-11-08', 'Homme', 'PA001014',
     '0611000014', 'anas.idrissi@example.ma', 'Souissi, Rabat', 'Professeur',
     'AB_POSITIF', 'CNOPS', 'ASS-PAT-014', 'Lamia Idrissi', '0621000014'),
    (15, 'Lahlou', 'Imane', 38, '1988-07-30', 'Femme', 'PA001015',
     '0611000015', 'imane.lahlou@example.ma', 'Gueliz, Marrakech', 'Médecin généraliste',
     'O_NEGATIF', 'CNSS', 'ASS-PAT-015', 'Yassine Lahlou', '0621000015'),
    (16, 'Mansouri', 'Rachid', 46, '1980-03-12', 'Homme', 'PA001016',
     '0611000016', 'rachid.mansouri@example.ma', 'Malabata, Tanger', 'Entrepreneur',
     'A_NEGATIF', 'Assurance privée', 'ASS-PAT-016', 'Souad Mansouri', '0621000016'),
    (17, 'Naciri', 'Aya', 24, '2002-05-21', 'Femme', 'PA001017',
     '0611000017', 'aya.naciri@example.ma', 'Narjiss, Fès', 'Designer',
     'B_NEGATIF', 'CNSS', 'ASS-PAT-017', 'Hassan Naciri', '0621000017'),
    (18, 'Ouazzani', 'Omar', 61, '1965-09-14', 'Homme', 'PA001018',
     '0611000018', 'omar.ouazzani@example.ma', 'Californie, Casablanca', 'Retraité',
     'AB_NEGATIF', 'CNOPS', 'ASS-PAT-018', 'Sara Ouazzani', '0621000018'),
    (19, 'Tazi', 'Hiba', 31, '1995-12-03', 'Femme', 'PA001019',
     '0611000019', 'hiba.tazi@example.ma', 'Agdal, Rabat', 'Journaliste',
     'O_POSITIF', 'CNSS', 'ASS-PAT-019', 'Mehdi Tazi', '0621000019'),
    (20, 'Zerouali', 'Samir', 36, '1990-06-25', 'Homme', 'PA001020',
     '0611000020', 'samir.zerouali@example.ma', 'Bourgogne, Casablanca', 'Consultant',
     'A_POSITIF', 'Assurance privée', 'ASS-PAT-020', 'Nadia Zerouali', '0621000020');

-- =============================================================================
-- MODULE D'AUTHENTIFICATION ET D'AUTORISATION
-- =============================================================================

-- Rôles applicatifs correspondant à l'énumération RoleType.
CREATE TABLE roles (
    id_role BIGINT NOT NULL AUTO_INCREMENT,
    libelle VARCHAR(100) NOT NULL,
    type ENUM('ADMIN', 'MEDECIN', 'SECRETAIRE') NOT NULL,
    CONSTRAINT pk_roles PRIMARY KEY (id_role),
    CONSTRAINT uk_roles_libelle UNIQUE (libelle),
    CONSTRAINT uk_roles_type UNIQUE (type)
);

-- Privilèges unitaires utilisés par le service d'autorisation.
CREATE TABLE privileges (
    id_privilege BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(100) NOT NULL,
    libelle VARCHAR(150) NOT NULL,
    CONSTRAINT pk_privileges PRIMARY KEY (id_privilege),
    CONSTRAINT uk_privileges_code UNIQUE (code)
);

-- Informations communes de la classe Utilisateur.
CREATE TABLE utilisateurs (
    id_utilisateur BIGINT NOT NULL AUTO_INCREMENT,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    email VARCHAR(190) NOT NULL,
    adresse VARCHAR(255),
    cin VARCHAR(30),
    tel VARCHAR(30),
    sexe ENUM('Homme', 'Femme'),
    login VARCHAR(60) NOT NULL,
    mot_de_passe VARCHAR(255) NOT NULL,
    last_login_date DATETIME,
    date_naissance DATE,
    avatar VARCHAR(500),
    CONSTRAINT pk_utilisateurs PRIMARY KEY (id_utilisateur),
    CONSTRAINT uk_utilisateurs_email UNIQUE (email),
    CONSTRAINT uk_utilisateurs_login UNIQUE (login),
    CONSTRAINT uk_utilisateurs_cin UNIQUE (cin)
);

-- Employés opérationnels du cabinet. Un administrateur n'est pas un membre du staff.
CREATE TABLE staff (
    id_utilisateur BIGINT NOT NULL,
    salaire DECIMAL(12, 2),
    prime DECIMAL(12, 2),
    date_recrutement DATE,
    solde_conge INT NOT NULL DEFAULT 0,
    matricule VARCHAR(40) NOT NULL,
    fonction VARCHAR(120),
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_staff PRIMARY KEY (id_utilisateur),
    CONSTRAINT uk_staff_matricule UNIQUE (matricule),
    CONSTRAINT fk_staff_utilisateur FOREIGN KEY (id_utilisateur)
        REFERENCES utilisateurs (id_utilisateur) ON DELETE CASCADE
);

CREATE TABLE medecins (
    id_utilisateur BIGINT NOT NULL,
    specialite VARCHAR(150) NOT NULL,
    numero_ordre VARCHAR(80) NOT NULL,
    grade VARCHAR(100),
    CONSTRAINT pk_medecins PRIMARY KEY (id_utilisateur),
    CONSTRAINT uk_medecins_numero_ordre UNIQUE (numero_ordre),
    CONSTRAINT fk_medecins_staff FOREIGN KEY (id_utilisateur)
        REFERENCES staff (id_utilisateur) ON DELETE CASCADE
);

CREATE TABLE secretaires (
    id_utilisateur BIGINT NOT NULL,
    poste VARCHAR(120) NOT NULL,
    niveau_etude VARCHAR(120),
    langues VARCHAR(255),
    CONSTRAINT pk_secretaires PRIMARY KEY (id_utilisateur),
    CONSTRAINT fk_secretaires_staff FOREIGN KEY (id_utilisateur)
        REFERENCES staff (id_utilisateur) ON DELETE CASCADE
);

-- Profil technique de l'administrateur, directement rattaché à Utilisateur.
CREATE TABLE administrateurs (
    id_utilisateur BIGINT NOT NULL,
    niveau_acces VARCHAR(80) NOT NULL,
    perimetre_administration VARCHAR(255),
    date_nomination DATE,
    CONSTRAINT pk_administrateurs PRIMARY KEY (id_utilisateur),
    CONSTRAINT fk_administrateurs_utilisateur FOREIGN KEY (id_utilisateur)
        REFERENCES utilisateurs (id_utilisateur) ON DELETE CASCADE
);

-- Association prévue par RoleRepo pour attribuer un ou plusieurs rôles.
CREATE TABLE utilisateur_roles (
    id_utilisateur BIGINT NOT NULL,
    id_role BIGINT NOT NULL,
    CONSTRAINT pk_utilisateur_roles PRIMARY KEY (id_utilisateur, id_role),
    CONSTRAINT fk_utilisateur_roles_utilisateur
        FOREIGN KEY (id_utilisateur)
        REFERENCES utilisateurs (id_utilisateur)
        ON DELETE CASCADE,
    CONSTRAINT fk_utilisateur_roles_role
        FOREIGN KEY (id_role)
        REFERENCES roles (id_role)
        ON DELETE CASCADE
);

-- Association entre les rôles et leurs privilèges.
CREATE TABLE role_privileges (
    id_role BIGINT NOT NULL,
    id_privilege BIGINT NOT NULL,
    CONSTRAINT pk_role_privileges PRIMARY KEY (id_role, id_privilege),
    CONSTRAINT fk_role_privileges_role
        FOREIGN KEY (id_role)
        REFERENCES roles (id_role)
        ON DELETE CASCADE,
    CONSTRAINT fk_role_privileges_privilege
        FOREIGN KEY (id_privilege)
        REFERENCES privileges (id_privilege)
        ON DELETE CASCADE
);

-- Index utiles pour les recherches d'authentification et d'autorisation.
CREATE INDEX idx_utilisateurs_nom ON utilisateurs (nom, prenom);
CREATE INDEX idx_utilisateur_roles_role ON utilisateur_roles (id_role);
CREATE INDEX idx_role_privileges_privilege ON role_privileges (id_privilege);

-- Rôles initiaux.
INSERT INTO roles (id_role, libelle, type)
VALUES
    (1, 'Administrateur', 'ADMIN'),
    (2, 'Médecin dentiste', 'MEDECIN'),
    (3, 'Secrétaire', 'SECRETAIRE');

-- Privilèges limités aux deux modules effectivement présents.
INSERT INTO privileges (id_privilege, code, libelle)
VALUES
    (1, 'AUTH_SESSION_MANAGE', 'Se connecter et se déconnecter'),
    (2, 'PROFILE_SELF_MANAGE', 'Consulter et modifier son propre profil et son mot de passe'),
    (9, 'PATIENT_CREATE', 'Créer une fiche patient'),
    (10, 'PATIENT_READ', 'Rechercher et consulter les informations administratives des patients'),
    (11, 'PATIENT_UPDATE', 'Modifier les informations administratives des patients'),
    (14, 'MEDICAL_RECORD_CREATE', 'Créer un dossier médical'),
    (15, 'MEDICAL_RECORD_READ', 'Consulter un dossier médical'),
    (16, 'MEDICAL_ANTECEDENT_MANAGE', 'Gérer les antécédents médicaux');

-- Attribution des privilèges aux rôles.
INSERT INTO role_privileges (id_role, id_privilege)
VALUES
    (1, 1), (1, 2), (1, 9), (1, 10), (1, 11), (1, 14), (1, 15), (1, 16),
    (2, 1), (2, 2), (2, 9), (2, 10), (2, 11), (2, 14), (2, 15), (2, 16),
    (3, 1), (3, 2), (3, 9), (3, 10), (3, 11), (3, 14), (3, 15), (3, 16);

-- Comptes de démonstration. Les mots de passe sont hashés avec BCrypt, coût 10.
-- Valeurs à saisir dans LoginUI : Admin@2025, Medecin@2025 et Secretariat@2025.
INSERT INTO utilisateurs (
    id_utilisateur, nom, prenom, email, adresse, cin, tel, sexe,
    login, mot_de_passe, last_login_date, date_naissance, avatar
)
VALUES
    (1, 'Omar', 'Admin', 'admin.omar@dentalpro.ma', 'Casablanca',
     'ADMIN001', '0600000001', 'Homme', 'admin.omar',
     '$2a$10$0/hyu1W9iF68gLrkwd4//uzF7J8xOgbklfjNLnY7ajG41vbA.Q01y',
     NULL, '1990-05-10', NULL),
    (2, 'Amine', 'Dentiste', 'dr.amine@dentalpro.ma', 'Casablanca',
     'MED001', '0600000002', 'Homme', 'dr.amine',
     '$2a$10$GAKoXkOb.13cAw8NrlwTauahMDR4AmTOBzFS6VT.mMMghaygFMEPC',
     NULL, '1988-03-20', NULL),
    (3, 'Amina', 'Secrétaire', 'amina@dentalpro.ma', 'Casablanca',
     'SEC001', '0600000003', 'Femme', 'amina.secretariat',
     '$2a$10$VXtRZHMzE1Rrjt2SOOZb/OsYUTncHgJwpswqjebr/0mL2ss476ieS',
     NULL, '1995-09-15', NULL);

-- admin.omar         / Admin@2025
-- dr.amine           / Medecin@2025
-- amina.secretariat  / Secretariat@2025

-- Un rôle initial par compte, compatible avec Utilisateur.role.
INSERT INTO utilisateur_roles (id_utilisateur, id_role)
VALUES
    (1, 1),
    (2, 2),
    (3, 3);

INSERT INTO staff (
    id_utilisateur, salaire, prime, date_recrutement, solde_conge,
    matricule, fonction, actif
) VALUES
    (2, 18000.00, 2500.00, '2022-01-10', 24, 'MED-0001', 'Médecin dentiste', TRUE),
    (3, 7500.00, 800.00, '2023-06-01', 18, 'SEC-0001', 'Secrétaire médicale', TRUE);

INSERT INTO medecins (id_utilisateur, specialite, numero_ordre, grade)
VALUES (2, 'Chirurgie dentaire et odontologie conservatrice', 'ODM-CASA-45821',
        'Médecin dentiste principal');

INSERT INTO secretaires (id_utilisateur, poste, niveau_etude, langues)
VALUES (3, 'Secrétaire médicale', 'Bac+2 - Secrétariat médical',
        'Arabe, Français, Anglais');

INSERT INTO administrateurs (
    id_utilisateur, niveau_acces, perimetre_administration, date_nomination
) VALUES (1, 'SUPER_ADMIN', 'Configuration, sécurité et gestion globale des utilisateurs',
          '2026-01-01');

-- =============================================================================
-- DOSSIER MÉDICAL INITIAL DU PATIENT
-- =============================================================================

-- Relation un-à-un : un patient possède au maximum un dossier médical.
-- Les antécédents restent directement liés au patient et non au dossier.
CREATE TABLE dossiers_medicaux (
    id_dossier BIGINT NOT NULL AUTO_INCREMENT,
    numero_dossier VARCHAR(30) NOT NULL,
    id_patient BIGINT NOT NULL,
    id_medecin_createur BIGINT,
    date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    date_derniere_mise_a_jour DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_dossiers_medicaux PRIMARY KEY (id_dossier),
    CONSTRAINT uk_dossiers_medicaux_numero UNIQUE (numero_dossier),
    CONSTRAINT uk_dossiers_medicaux_patient UNIQUE (id_patient),
    CONSTRAINT fk_dossiers_medicaux_patient
        FOREIGN KEY (id_patient)
        REFERENCES patients (id_patient)
        ON DELETE CASCADE,
    CONSTRAINT fk_dossiers_medicaux_medecin
        FOREIGN KEY (id_medecin_createur)
        REFERENCES utilisateurs (id_utilisateur)
        ON DELETE SET NULL
);

-- Dossiers initiaux des patients de démonstration, créés par le dentiste.
INSERT INTO dossiers_medicaux (
    numero_dossier, id_patient, id_medecin_createur
)
SELECT CONCAT('DM-', LPAD(id_patient, 8, '0')), id_patient, 2
FROM patients;

-- =============================================================================
-- RÉFÉRENTIEL DES ANTÉCÉDENTS ET ASSOCIATION AUX PATIENTS
-- =============================================================================

-- Structure correspondant exactement à la classe Antecedent. Le niveau de
-- priorité appartient au référentiel et s'applique à tous les patients.
-- Le catalogue est proposé sous forme de cases à cocher dans l'interface.
CREATE TABLE antecedents (
    id_antecedent BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(80) NOT NULL,
    type ENUM(
        'CONTRE_INDICATION',
        'ALLERGIE',
        'MALADIE_CHRONIQUE',
        'MALADIE_HEREDITAIRE',
        'TRAITEMENT_EN_COURS',
        'CHIRURGIE_ANTERIEURE',
        'HABITUDE_A_RISQUE',
        'AUTRE'
    ) NOT NULL,
    libelle VARCHAR(200) NOT NULL,
    description VARCHAR(500),
    priorite ENUM('CRITIQUE', 'ELEVEE', 'MOYENNE', 'FAIBLE') NOT NULL DEFAULT 'MOYENNE',
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_antecedents PRIMARY KEY (id_antecedent),
    CONSTRAINT uk_antecedents_code UNIQUE (code)
);

--
-- Relation plusieurs-à-plusieurs Patient <-> Antecedent.
-- Une ligne existe uniquement lorsque l'antécédent est coché pour le patient.
--
CREATE TABLE patient_antecedents (
    id_patient BIGINT NOT NULL,
    id_antecedent BIGINT NOT NULL,
    CONSTRAINT pk_patient_antecedents PRIMARY KEY (id_patient, id_antecedent),
    CONSTRAINT fk_patient_antecedents_patient
        FOREIGN KEY (id_patient)
        REFERENCES patients (id_patient)
        ON DELETE CASCADE,
    CONSTRAINT fk_patient_antecedents_antecedent
        FOREIGN KEY (id_antecedent)
        REFERENCES antecedents (id_antecedent)
        ON DELETE CASCADE
);

CREATE INDEX idx_antecedents_priorite ON antecedents (priorite, actif);
CREATE INDEX idx_antecedents_type ON antecedents (type, actif);
CREATE INDEX idx_patient_antecedents_antecedent
    ON patient_antecedents (id_antecedent);

-- Référentiel initial. La priorité aide l'interface à afficher les risques majeurs en premier.
INSERT INTO antecedents (id_antecedent, code, type, libelle, description, priorite)
VALUES
    (1, 'ALLERGIE_ANESTHESIQUE', 'ALLERGIE',
     'Allergie aux anesthésiques locaux',
     'Risque de réaction grave pendant une anesthésie dentaire.', 'CRITIQUE'),
    (2, 'ALLERGIE_PENICILLINE', 'ALLERGIE',
     'Allergie à la pénicilline ou aux antibiotiques',
     'À vérifier avant toute prescription antibiotique.', 'CRITIQUE'),
    (3, 'CONTRE_INDICATION_ASPIRINE', 'CONTRE_INDICATION',
     'Contre-indication ou allergie à l’aspirine',
     'À vérifier avant prescription et en cas de risque hémorragique.', 'CRITIQUE'),
    (4, 'ALLERGIE_LATEX', 'ALLERGIE',
     'Allergie au latex ou aux matériaux dentaires', NULL, 'ELEVEE'),
    (5, 'ANTICOAGULANT', 'TRAITEMENT_EN_COURS',
     'Traitement anticoagulant ou antiagrégant',
     'Influence le risque hémorragique pendant et après les soins.', 'CRITIQUE'),
    (6, 'BISPHOSPHONATES', 'TRAITEMENT_EN_COURS',
     'Traitement par bisphosphonates ou anti-résorptifs',
     'Risque d’ostéonécrose lors de certains actes invasifs.', 'CRITIQUE'),
    (7, 'TROUBLE_COAGULATION', 'MALADIE_CHRONIQUE',
     'Trouble de coagulation ou risque hémorragique', NULL, 'CRITIQUE'),
    (8, 'CARDIOPATHIE', 'MALADIE_CHRONIQUE',
     'Maladie cardiovasculaire, valve ou pacemaker', NULL, 'ELEVEE'),
    (9, 'DIABETE', 'MALADIE_CHRONIQUE', 'Diabète',
     'Peut modifier la cicatrisation et le risque infectieux.', 'ELEVEE'),
    (10, 'GROSSESSE', 'CONTRE_INDICATION', 'Grossesse ou allaitement',
     'À prendre en compte pour la radiologie et les prescriptions.', 'ELEVEE'),
    (11, 'MALADIE_INFECTIEUSE', 'MALADIE_CHRONIQUE',
     'Hépatite, VIH ou autre maladie infectieuse', NULL, 'ELEVEE'),
    (12, 'ASTHME', 'MALADIE_CHRONIQUE', 'Asthme ou maladie respiratoire', NULL, 'MOYENNE'),
    (13, 'EPILEPSIE', 'MALADIE_CHRONIQUE', 'Épilepsie ou trouble neurologique', NULL, 'ELEVEE'),
    (14, 'MALADIE_RENALE_HEPATIQUE', 'MALADIE_CHRONIQUE',
     'Maladie rénale ou hépatique', 'Peut modifier le choix et le dosage des médicaments.', 'ELEVEE'),
    (15, 'REACTION_SOIN_DENTAIRE', 'CONTRE_INDICATION',
     'Réaction antérieure à une anesthésie ou à un soin dentaire', NULL, 'ELEVEE'),
    (16, 'MALADIE_HEREDITAIRE', 'MALADIE_HEREDITAIRE',
     'Maladie héréditaire importante', NULL, 'MOYENNE'),
    (17, 'CHIRURGIE_IMPORTANTE', 'CHIRURGIE_ANTERIEURE',
     'Intervention chirurgicale ou hospitalisation importante', NULL, 'MOYENNE'),
    (18, 'TABAC_ALCOOL', 'HABITUDE_A_RISQUE',
     'Tabac, alcool ou autre habitude à risque', NULL, 'MOYENNE'),
    (19, 'AUTRE_ANTECEDENT', 'AUTRE', 'Autre information médicale importante', NULL, 'FAIBLE');

-- Aucune association n'est insérée automatiquement : l'utilisateur choisit
-- les antécédents du patient dans l'interface lors de son enregistrement.
