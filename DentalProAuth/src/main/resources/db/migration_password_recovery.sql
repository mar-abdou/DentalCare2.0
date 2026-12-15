-- Run once on the selected DentalPro database. Contains no seed data.
CREATE TABLE IF NOT EXISTS password_recovery (
    id_utilisateur BIGINT PRIMARY KEY,
    account_binding BINARY(32) NOT NULL,
    code_hash VARCHAR(60),
    grant_hash BINARY(32),
    expires_at BIGINT NOT NULL,
    attempts_left INT NOT NULL,
    CONSTRAINT fk_recovery_user FOREIGN KEY (id_utilisateur)
        REFERENCES utilisateurs (id_utilisateur) ON DELETE CASCADE
) ENGINE=InnoDB;
