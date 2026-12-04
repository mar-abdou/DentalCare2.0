package ma.dentalPro.repository.mySql.patient;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.domain.patient.DossierMedical;
import ma.dentalPro.domain.patient.Patient;
import ma.dentalPro.repository.api.patient.DossierMedicalRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.repository.jdbc.RowMappers;
import ma.dentalPro.shared.RepositoryException;

/** Implémentation JDBC/MySQL du repository des dossiers médicaux. */
public class DossierMedicalRepoImpl implements DossierMedicalRepo {

    private static final String COLUMNS = """
            id_dossier, numero_dossier, id_patient, id_medecin_createur,
            date_creation, date_derniere_mise_a_jour
            """;
    private final Connection connection;

    public DossierMedicalRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<DossierMedical> findAll() {
        return find("SELECT " + COLUMNS + " FROM dossiers_medicaux ORDER BY id_dossier", null);
    }

    @Override
    public DossierMedical findById(Long identity) {
        if (identity == null) return null;
        var dossiers = find("SELECT " + COLUMNS + " FROM dossiers_medicaux WHERE id_dossier = ?",
                null, identity);
        return dossiers.isEmpty() ? null : dossiers.getFirst();
    }

    @Override
    public DossierMedical findByPatientId(Long patientId) {
        if (patientId == null) return null;
        var patient = new Patient();
        patient.setIdPatient(patientId);
        return findByPatient(patient);
    }

    @Override
    public DossierMedical findByPatient(Patient patient) {
        if (patient == null || patient.getIdPatient() == null) return null;
        var dossiers = find("SELECT " + COLUMNS + " FROM dossiers_medicaux WHERE id_patient = ?",
                patient, patient.getIdPatient());
        return dossiers.isEmpty() ? null : dossiers.getFirst();
    }

    @Override
    public DossierMedical save(DossierMedical dossier) {
        requireDossier(dossier);
        var sql = """
                INSERT INTO dossiers_medicaux (
                    numero_dossier, id_patient, id_medecin_createur,
                    date_creation, date_derniere_mise_a_jour
                ) VALUES (?, ?, ?, ?, ?)
                """;
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, true,
                    dossier.getNumeroDossier(), dossier.getPatientProprietaire().getIdPatient(),
                    medecinId(dossier), Timestamp.valueOf(dossier.getDateCreation()),
                    Timestamp.valueOf(dossier.getDateDerniereMiseAJour()));
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout du dossier médical", affectedRows);
            if (affectedRows == 0) throw new RepositoryException("Aucun dossier médical n'a été ajouté");

            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant de dossier");
            }
            dossier.setIdDossier(generatedKeys.getLong(1));
            return dossier;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'ajout du dossier médical", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(DossierMedical dossier) {
        if (dossier == null || dossier.getIdDossier() == null) return false;
        requireDossier(dossier);
        dossier.actualiserDateModification();
        return executeUpdate("""
                UPDATE dossiers_medicaux
                SET numero_dossier = ?, id_patient = ?, id_medecin_createur = ?,
                    date_creation = ?, date_derniere_mise_a_jour = ?
                WHERE id_dossier = ?
                """, "Modification du dossier médical",
                dossier.getNumeroDossier(), dossier.getPatientProprietaire().getIdPatient(),
                medecinId(dossier), Timestamp.valueOf(dossier.getDateCreation()),
                Timestamp.valueOf(dossier.getDateDerniereMiseAJour()), dossier.getIdDossier()) > 0;
    }

    @Override
    public boolean delete(DossierMedical dossier) {
        return dossier != null && deleteById(dossier.getIdDossier());
    }

    @Override
    public boolean deleteById(Long identity) {
        return identity != null && executeUpdate(
                "DELETE FROM dossiers_medicaux WHERE id_dossier = ?",
                "Suppression du dossier médical", identity) > 0;
    }

    private List<DossierMedical> find(String sql, Patient knownPatient, Object... parameters) {
        var dossiers = new ArrayList<DossierMedical>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                var patient = knownPatient;
                if (patient == null) {
                    patient = new Patient();
                    patient.setIdPatient(resultSet.getLong("id_patient"));
                }
                dossiers.add(RowMappers.toDossierMedical(resultSet, patient));
            }
            return dossiers;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des dossiers médicaux", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    private int executeUpdate(String sql, String operation, Object... parameters) {
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows(operation, affectedRows);
            return affectedRows;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur JDBC : " + operation, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private void requireDossier(DossierMedical dossier) {
        if (dossier == null
                || dossier.getNumeroDossier() == null || dossier.getNumeroDossier().isBlank()
                || dossier.getPatientProprietaire() == null
                || dossier.getPatientProprietaire().getIdPatient() == null
                || dossier.getDateCreation() == null
                || dossier.getDateDerniereMiseAJour() == null) {
            throw new IllegalArgumentException("Le numéro, le patient et les dates du dossier sont obligatoires");
        }
    }

    private Long medecinId(DossierMedical dossier) {
        return dossier.getMedecinCreateur() == null ? null : dossier.getMedecinCreateur().getId();
    }
}
