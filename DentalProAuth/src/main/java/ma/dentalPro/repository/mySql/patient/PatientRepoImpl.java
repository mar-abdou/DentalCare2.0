package ma.dentalPro.repository.mySql.patient;

import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import ma.dentalPro.domain.patient.Patient;

import ma.dentalPro.repository.api.patient.AntecedentRepo;
import ma.dentalPro.repository.api.patient.DossierMedicalRepo;
import ma.dentalPro.repository.api.patient.PatientRepo;

import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.repository.jdbc.RowMappers;

import ma.dentalPro.shared.RepositoryException;

/**
 * Repository JDBC/MySQL chargé de la gestion
 * des patients et de leurs informations administratives.
 */
public class PatientRepoImpl implements PatientRepo {

    // Colonnes de la table patients

    private static final String SELECT_COLUMNS = """
            id_patient,
            nom,
            prenom,
            age,
            date_naissance,
            sexe,
            cin,
            telephone,
            email,
            adresse,
            profession,
            groupe_sanguin,
            mutuelle,
            numero_assurance,
            contact_urgence_nom,
            contact_urgence_telephone,
            passeport,
            archive
            """;

    private final Connection connection;

    private final AntecedentRepo antecedentRepo;

    private final DossierMedicalRepo dossierMedicalRepo;

    // Constructeur

    public PatientRepoImpl(Connection connection) {

        this.connection = connection;

        this.antecedentRepo =
                new AntecedentRepoImpl(connection);

        this.dossierMedicalRepo =
                new DossierMedicalRepoImpl(connection);
    }

    // Récupérer tous les patients actifs

    @Override
    public List<Patient> findAll() {

        String sql = "SELECT " + SELECT_COLUMNS + """
                 FROM patients
                 WHERE archive = FALSE
                 ORDER BY nom, prenom, id_patient
                """;

        return findPatients(sql);
    }

    // Rechercher un patient par identifiant

    @Override
    public Patient findById(Long identity) {

        if (identity == null) {

            return null;
        }

        String sql = "SELECT " + SELECT_COLUMNS + """
                 FROM patients
                 WHERE id_patient = ?
                """;

        List<Patient> patients =
                findPatients(sql, identity);

        return patients.isEmpty()
                ? null
                : patients.get(0);
    }

    // Recherche multicritère des patients actifs

    @Override
    public List<Patient> findByNomLike(String mc) {

        if (mc == null || mc.isBlank()) {

            return findAll();
        }

        String motif = "%" + mc.trim() + "%";

        String sql = "SELECT " + SELECT_COLUMNS + """
                 FROM patients
                 WHERE archive = FALSE
                 AND (
                        LOWER(nom) LIKE LOWER(?)
                        OR LOWER(prenom) LIKE LOWER(?)
                        OR LOWER(CONCAT_WS(' ', nom, prenom))
                            LIKE LOWER(?)
                        OR LOWER(CONCAT_WS(' ', prenom, nom))
                            LIKE LOWER(?)
                        OR telephone LIKE ?
                        OR LOWER(cin) LIKE LOWER(?)
                        OR LOWER(passeport) LIKE LOWER(?)
                        OR LOWER(email) LIKE LOWER(?)
                        OR CAST(id_patient AS CHAR) LIKE ?
                 )
                 ORDER BY nom, prenom, id_patient
                """;

        return findPatients(
                sql,
                motif,
                motif,
                motif,
                motif,
                motif,
                motif,
                motif,
                motif,
                motif
        );
    }

    // Ajouter un nouveau patient

    @Override
    public Patient save(Patient patient) {

        requirePatient(patient);

        String sql = """
                INSERT INTO patients (
                    nom,
                    prenom,
                    age,
                    date_naissance,
                    sexe,
                    cin,
                    telephone,
                    email,
                    adresse,
                    profession,
                    groupe_sanguin,
                    mutuelle,
                    numero_assurance,
                    contact_urgence_nom,
                    contact_urgence_telephone,
                    passeport,
                    archive
                )
                VALUES (
                    ?, ?, ?, ?, ?, ?, ?, ?,
                    ?, ?, ?, ?, ?, ?, ?, ?,
                    FALSE
                )
                """;

        PreparedStatement statement = null;

        ResultSet generatedKeys = null;

        try {

            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    true,
                    patientParameters(patient)
            );

            int affectedRows =
                    statement.executeUpdate();

            JdbcUtil.logAffectedRows(
                    "Ajout du patient",
                    affectedRows
            );

            if (affectedRows == 0) {

                throw new RepositoryException(
                        "Aucun patient n'a été ajouté"
                );
            }

            generatedKeys =
                    statement.getGeneratedKeys();

            if (!generatedKeys.next()) {

                throw new RepositoryException(
                        "MySQL n'a retourné aucun identifiant patient"
                );
            }

            patient.setIdPatient(
                    generatedKeys.getLong(1)
            );

            patient.setArchive(false);

            return patient;

        } catch (SQLException exception) {

            throw JdbcUtil.dataAccessException(
                    "Erreur pendant l'enregistrement du patient",
                    exception
            );

        } finally {

            JdbcUtil.closeResource(generatedKeys);

            JdbcUtil.closeResource(statement);
        }
    }

    // Modifier les informations d'un patient actif

    @Override
    public boolean update(Patient patient) {

        if (patient == null
                || patient.getIdPatient() == null) {

            return false;
        }

        requirePatient(patient);

        String sql = """
                UPDATE patients SET
                    nom = ?,
                    prenom = ?,
                    age = ?,
                    date_naissance = ?,
                    sexe = ?,
                    cin = ?,
                    telephone = ?,
                    email = ?,
                    adresse = ?,
                    profession = ?,
                    groupe_sanguin = ?,
                    mutuelle = ?,
                    numero_assurance = ?,
                    contact_urgence_nom = ?,
                    contact_urgence_telephone = ?,
                    passeport = ?
                WHERE id_patient = ?
                AND archive = FALSE
                """;

        PreparedStatement statement = null;

        try {

            var parameters = new ArrayList<>(
                    Arrays.asList(
                            patientParameters(patient)
                    )
            );

            parameters.add(
                    patient.getIdPatient()
            );

            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    false,
                    parameters.toArray()
            );

            int affectedRows =
                    statement.executeUpdate();

            JdbcUtil.logAffectedRows(
                    "Modification du patient",
                    affectedRows
            );

            if (affectedRows == 0) {

                return patientExists(
                        patient.getIdPatient()
                );
            }

            return true;

        } catch (SQLException exception) {

            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification du patient "
                            + patient.getIdPatient(),
                    exception
            );

        } finally {

            JdbcUtil.closeResource(statement);
        }
    }

    // Archiver un patient à partir de son entité

    @Override
    public boolean delete(Patient patient) {

        if (patient == null) {

            return false;
        }

        boolean archived = deleteById(
                patient.getIdPatient()
        );

        if (archived) {

            patient.setArchive(true);
        }

        return archived;
    }

    // Archivage logique du patient

    @Override
    public boolean deleteById(Long identity) {

        if (identity == null) {

            return false;
        }

        String sql = """
                UPDATE patients
                SET archive = TRUE
                WHERE id_patient = ?
                AND archive = FALSE
                """;

        PreparedStatement statement = null;

        try {

            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    false,
                    identity
            );

            int affectedRows =
                    statement.executeUpdate();

            JdbcUtil.logAffectedRows(
                    "Archivage du patient",
                    affectedRows
            );

            return affectedRows > 0;

        } catch (SQLException exception) {

            throw JdbcUtil.dataAccessException(
                    "Erreur pendant l'archivage du patient "
                            + identity,
                    exception
            );

        } finally {

            JdbcUtil.closeResource(statement);
        }
    }

    // Récupérer les patients archivés

    @Override
    public List<Patient> findArchived() {

        String sql = "SELECT " + SELECT_COLUMNS + """
                 FROM patients
                 WHERE archive = TRUE
                 ORDER BY nom, prenom, id_patient
                """;

        return findPatients(sql);
    }

    // Restaurer un patient archivé

    @Override
    public boolean restore(Long id) {

        if (id == null) {

            return false;
        }

        String sql = """
                UPDATE patients
                SET archive = FALSE
                WHERE id_patient = ?
                AND archive = TRUE
                """;

        try (
                var statement =
                        JdbcUtil.prepareStatement(
                                connection,
                                sql,
                                false,
                                id
                        )
        ) {

            int affectedRows =
                    statement.executeUpdate();

            JdbcUtil.logAffectedRows(
                    "Restauration du patient",
                    affectedRows
            );

            return affectedRows > 0;

        } catch (SQLException exception) {

            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la restauration du patient "
                            + id,
                    exception
            );
        }
    }

    // Exécuter une requête de lecture des patients

    private List<Patient> findPatients(
            String sql,
            Object... parameters
    ) {

        List<Patient> patients =
                new ArrayList<>();

        PreparedStatement statement = null;

        ResultSet resultSet = null;

        try {

            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    false,
                    parameters
            );

            resultSet =
                    statement.executeQuery();

            while (resultSet.next()) {

                Patient patient =
                        RowMappers.toPatient(resultSet);

                // Chargement du passeport

                patient.setPasseport(
                        resultSet.getString("passeport")
                );

                // Chargement du statut d'archivage

                patient.setArchive(
                        resultSet.getBoolean("archive")
                );

                patients.add(patient);
            }

        } catch (SQLException exception) {

            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la lecture des patients",
                    exception
            );

        } finally {

            JdbcUtil.closeResource(resultSet);

            JdbcUtil.closeResource(statement);
        }

        // Chargement des relations après fermeture
        // du ResultSet principal

        patients.forEach(
                this::chargerRelations
        );

        return patients;
    }

    // Charger les relations du patient

    private void chargerRelations(Patient patient) {

        patient.chargerAntecedents(

                antecedentRepo.findByPatientId(
                        patient.getIdPatient()
                )
        );

        patient.setDossierMedical(

                dossierMedicalRepo.findByPatient(
                        patient
                )
        );
    }

    // Préparer les paramètres SQL

    private Object[] patientParameters(
            Patient patient
    ) {

        return new Object[] {

                patient.getNom(),

                patient.getPrenom(),

                patient.getAge(),

                patient.getDateNaissance() == null
                        ? null
                        : Date.valueOf(
                        patient.getDateNaissance()
                ),

                patient.getSexe() == null
                        ? null
                        : patient.getSexe().name(),

                normalize(patient.getCin()),

                patient.getTelephone(),

                patient.getEmail(),

                patient.getAdresse(),

                patient.getProfession(),

                patient.getGroupeSanguin() == null
                        ? null
                        : patient.getGroupeSanguin().name(),

                patient.getMutuelle(),

                patient.getNumeroAssurance(),

                patient.getContactUrgenceNom(),

                patient.getContactUrgenceTelephone(),

                normalize(patient.getPasseport())
        };
    }

    // Vérifier les informations obligatoires

    private void requirePatient(Patient patient) {

        if (patient == null) {

            throw new IllegalArgumentException(
                    "Le patient est obligatoire"
            );
        }

        if (patient.getNom() == null
                || patient.getNom().isBlank()) {

            throw new IllegalArgumentException(
                    "Le nom du patient est obligatoire"
            );
        }

        if (patient.getPrenom() == null
                || patient.getPrenom().isBlank()) {

            throw new IllegalArgumentException(
                    "Le prénom du patient est obligatoire"
            );
        }
    }

    // Vérifier l'existence d'un patient actif

    private boolean patientExists(Long patientId) {

        String sql = """
                SELECT 1
                FROM patients
                WHERE id_patient = ?
                AND archive = FALSE
                """;

        PreparedStatement statement = null;

        ResultSet resultSet = null;

        try {

            statement = JdbcUtil.prepareStatement(
                    connection,
                    sql,
                    false,
                    patientId
            );

            resultSet =
                    statement.executeQuery();

            return resultSet.next();

        } catch (SQLException exception) {

            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la vérification du patient "
                            + patientId,
                    exception
            );

        } finally {

            JdbcUtil.closeResource(resultSet);

            JdbcUtil.closeResource(statement);
        }
    }

    // Normaliser les champs facultatifs

    private static String normalize(String value) {

        if (value == null || value.isBlank()) {

            return null;
        }

        return value.trim();
    }
}