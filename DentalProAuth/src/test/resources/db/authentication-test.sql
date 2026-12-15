CREATE TABLE utilisateurs (
    id_utilisateur BIGINT PRIMARY KEY,
    nom VARCHAR(100), prenom VARCHAR(100), email VARCHAR(190), adresse VARCHAR(255),
    cin VARCHAR(30), tel VARCHAR(30), sexe VARCHAR(10), login VARCHAR(60) UNIQUE,
    mot_de_passe VARCHAR(255), last_login_date DATETIME, date_naissance DATE, avatar VARCHAR(500)
);

CREATE TABLE staff (
    id_utilisateur BIGINT PRIMARY KEY REFERENCES utilisateurs (id_utilisateur),
    salaire DECIMAL(12, 2), prime DECIMAL(12, 2), date_recrutement DATE,
    solde_conge INT, matricule VARCHAR(40), fonction VARCHAR(120), actif BOOLEAN NOT NULL
);

CREATE TABLE medecins (
    id_utilisateur BIGINT PRIMARY KEY REFERENCES staff (id_utilisateur),
    specialite VARCHAR(100), numero_ordre VARCHAR(50), grade VARCHAR(80)
);

CREATE TABLE secretaires (
    id_utilisateur BIGINT PRIMARY KEY REFERENCES staff (id_utilisateur),
    poste VARCHAR(100), niveau_etude VARCHAR(100), langues VARCHAR(255)
);

CREATE TABLE administrateurs (
    id_utilisateur BIGINT PRIMARY KEY REFERENCES utilisateurs (id_utilisateur),
    niveau_acces VARCHAR(80), perimetre_administration VARCHAR(255), date_nomination DATE
);

CREATE TABLE roles (
    id_role BIGINT PRIMARY KEY, libelle VARCHAR(100), type VARCHAR(20)
);

CREATE TABLE privileges (
    id_privilege BIGINT PRIMARY KEY, code VARCHAR(100), libelle VARCHAR(255)
);

CREATE TABLE utilisateur_roles (
    id_utilisateur BIGINT REFERENCES utilisateurs (id_utilisateur),
    id_role BIGINT REFERENCES roles (id_role),
    PRIMARY KEY (id_utilisateur, id_role)
);

CREATE TABLE role_privileges (
    id_role BIGINT REFERENCES roles (id_role),
    id_privilege BIGINT REFERENCES privileges (id_privilege),
    PRIMARY KEY (id_role, id_privilege)
);

INSERT INTO roles VALUES (1, 'Administrateur', 'ADMIN'), (2, 'Médecin', 'MEDECIN'),
    (3, 'Secrétaire', 'SECRETAIRE');
INSERT INTO privileges VALUES (1, 'PROFILE_SELF_MANAGE', 'Gérer son profil');
INSERT INTO role_privileges VALUES (1, 1), (2, 1), (3, 1);
