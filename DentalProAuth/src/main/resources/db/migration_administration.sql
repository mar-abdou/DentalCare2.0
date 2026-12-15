-- Après le schéma initial, sur la base DentalPro sélectionnée.
-- Les anciens liens restent intacts. RoleRepoImpl filtre les droits incompatibles
-- avec la matrice (patients pour ADMIN, clinique pour ADMIN et SECRETAIRE).
START TRANSACTION;

INSERT INTO privileges (code, libelle)
SELECT 'ADMIN_DASHBOARD_READ', 'Consulter le tableau de bord des comptes'
WHERE NOT EXISTS (SELECT 1 FROM privileges WHERE code = 'ADMIN_DASHBOARD_READ');

INSERT INTO role_privileges (id_role, id_privilege)
SELECT r.id_role, p.id_privilege
FROM roles r JOIN privileges p ON p.code = 'ADMIN_DASHBOARD_READ'
WHERE r.type = 'ADMIN' AND NOT EXISTS (
    SELECT 1 FROM role_privileges rp
    WHERE rp.id_role = r.id_role AND rp.id_privilege = p.id_privilege
);

COMMIT;

-- Audit des anciennes attributions ignorées par l'application.
SELECT r.type, p.code
FROM role_privileges rp
JOIN roles r ON r.id_role = rp.id_role
JOIN privileges p ON p.id_privilege = rp.id_privilege
WHERE (r.type = 'ADMIN' AND p.code LIKE 'PATIENT!_%' ESCAPE '!')
   OR (r.type <> 'MEDECIN' AND p.code LIKE 'MEDICAL!_%' ESCAPE '!')
   OR (r.type <> 'ADMIN' AND p.code = 'ADMIN_DASHBOARD_READ');
