package ma.dentalPro.repository.mySql.patient;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import ma.dentalPro.domain.enums.TypeAntecedent;
import ma.dentalPro.domain.patient.Antecedent;
import ma.dentalPro.repository.api.patient.AntecedentRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.repository.jdbc.RowMappers;
import ma.dentalPro.shared.RepositoryException;

/** Implémentation JDBC/MySQL du repository des antécédents. */
public class AntecedentRepoImpl implements AntecedentRepo {

    private static final String COLUMNS =
            "id_antecedent, code, type, libelle, description, priorite, actif";
    private final Connection connection;

    public AntecedentRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Antecedent> findAll() {
        return find("SELECT " + COLUMNS + " FROM antecedents ORDER BY priorite, libelle");
    }

    @Override
    public List<Antecedent> findActifs() {
        return find("SELECT " + COLUMNS
                + " FROM antecedents WHERE actif = TRUE ORDER BY priorite, libelle");
    }

    @Override
    public List<Antecedent> findByType(TypeAntecedent type) {
        if (type == null) return List.of();
        return find("SELECT " + COLUMNS
                + " FROM antecedents WHERE type = ? ORDER BY priorite, libelle", type.name());
    }

    @Override
    public List<Antecedent> findByPatientId(Long patientId) {
        if (patientId == null) return List.of();
        return find("""
                SELECT a.id_antecedent, a.code, a.type, a.libelle,
                       a.description, a.priorite, a.actif
                FROM antecedents a
                JOIN patient_antecedents pa ON pa.id_antecedent = a.id_antecedent
                WHERE pa.id_patient = ?
                ORDER BY a.priorite, a.libelle
                """, patientId);
    }

    @Override
    public Antecedent findById(Long identity) {
        if (identity == null) return null;
        var result = find("SELECT " + COLUMNS + " FROM antecedents WHERE id_antecedent = ?", identity);
        return result.isEmpty() ? null : result.getFirst();
    }

    @Override
    public Antecedent save(Antecedent antecedent) {
        requireAntecedent(antecedent);
        var sql = """
                INSERT INTO antecedents (code, type, libelle, description, priorite, actif)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, true,
                    antecedent.getCode(), antecedent.getType().name(), antecedent.getLibelle(),
                    antecedent.getDescription(), antecedent.getPriorite().name(), antecedent.isActif());
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout de l'antécédent", affectedRows);
            if (affectedRows == 0) throw new RepositoryException("Aucun antécédent n'a été ajouté");

            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant d'antécédent");
            }
            antecedent.setIdAntecedent(generatedKeys.getLong(1));
            return antecedent;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'ajout de l'antécédent", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Antecedent antecedent) {
        if (antecedent == null || antecedent.getIdAntecedent() == null) return false;
        requireAntecedent(antecedent);
        return executeUpdate("""
                UPDATE antecedents
                SET code = ?, type = ?, libelle = ?, description = ?, priorite = ?, actif = ?
                WHERE id_antecedent = ?
                """, "Modification de l'antécédent",
                antecedent.getCode(), antecedent.getType().name(), antecedent.getLibelle(),
                antecedent.getDescription(), antecedent.getPriorite().name(), antecedent.isActif(),
                antecedent.getIdAntecedent()) > 0;
    }

    @Override
    public boolean delete(Antecedent antecedent) {
        return antecedent != null && deleteById(antecedent.getIdAntecedent());
    }

    @Override
    public boolean deleteById(Long identity) {
        return identity != null && executeUpdate(
                "DELETE FROM antecedents WHERE id_antecedent = ?",
                "Suppression de l'antécédent", identity) > 0;
    }

    @Override
    public void replaceForPatient(Long patientId, Collection<Antecedent> antecedents) {
        if (patientId == null) {
            throw new IllegalArgumentException("L'identifiant du patient est obligatoire");
        }

        var transactionLocale = beginTransaction();
        try {
            executeUpdate("DELETE FROM patient_antecedents WHERE id_patient = ?",
                    "Réinitialisation des antécédents du patient", patientId);
            if (antecedents != null) {
                for (var antecedent : antecedents) {
                    if (antecedent != null && antecedent.getIdAntecedent() != null) {
                        executeUpdate("""
                                INSERT IGNORE INTO patient_antecedents (id_patient, id_antecedent)
                                VALUES (?, ?)
                                """, "Association de l'antécédent au patient",
                                patientId, antecedent.getIdAntecedent());
                    }
                }
            }
            if (transactionLocale) connection.commit();
        } catch (SQLException e) {
            rollback(transactionLocale);
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la validation des antécédents du patient", e);
        } catch (RuntimeException e) {
            rollback(transactionLocale);
            throw e;
        } finally {
            restoreAutoCommit(transactionLocale);
        }
    }

    private List<Antecedent> find(String sql, Object... parameters) {
        var antecedents = new ArrayList<Antecedent>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) antecedents.add(RowMappers.toAntecedent(resultSet));
            return antecedents;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des antécédents", e);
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

    private void requireAntecedent(Antecedent antecedent) {
        if (antecedent == null) throw new IllegalArgumentException("L'antécédent est obligatoire");
        if (antecedent.getCode() == null || antecedent.getCode().isBlank()
                || antecedent.getType() == null
                || antecedent.getLibelle() == null || antecedent.getLibelle().isBlank()
                || antecedent.getPriorite() == null) {
            throw new IllegalArgumentException("Code, type, libellé et priorité sont obligatoires");
        }
    }

    private boolean beginTransaction() {
        try {
            if (!connection.getAutoCommit()) return false;
            connection.setAutoCommit(false);
            return true;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Impossible de démarrer la transaction des antécédents", e);
        }
    }

    private void rollback(boolean transactionLocale) {
        if (!transactionLocale) return;
        try {
            connection.rollback();
        } catch (SQLException e) {
            System.err.println("Impossible d'annuler la transaction des antécédents : "
                    + e.getMessage());
        }
    }

    private void restoreAutoCommit(boolean transactionLocale) {
        if (!transactionLocale) return;
        try {
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            System.err.println("Impossible de restaurer l'auto-commit JDBC : " + e.getMessage());
        }
    }
}
