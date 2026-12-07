package ma.dentalPro.repository.mySql.agenda;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.domain.agenda.Indisponibilite;
import ma.dentalPro.repository.api.agenda.IndisponibiliteRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.repository.jdbc.RowMappers;
import ma.dentalPro.shared.RepositoryException;

/** Implémentation JDBC/MySQL du repository des indisponibilités. */
public class IndisponibiliteRepoImpl implements IndisponibiliteRepo {

    private static final String SELECT_BASE = """
            SELECT i.id_indisponibilite, i.id_medecin, i.debut, i.fin, i.motif,
                   u.nom AS medecin_nom, u.prenom AS medecin_prenom
            FROM indisponibilites i
            JOIN utilisateurs u ON u.id_utilisateur = i.id_medecin
            """;

    private final Connection connection;

    public IndisponibiliteRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Indisponibilite> findAll() {
        return find(SELECT_BASE + " ORDER BY i.debut, i.id_indisponibilite");
    }

    @Override
    public Indisponibilite findById(Long identity) {
        if (identity == null) return null;
        var result = find(SELECT_BASE + " WHERE i.id_indisponibilite = ?", identity);
        return result.isEmpty() ? null : result.getFirst();
    }

    @Override
    public List<Indisponibilite> findByMedecin(Long idMedecin) {
        if (idMedecin == null) return List.of();
        return find(SELECT_BASE + " WHERE i.id_medecin = ? ORDER BY i.debut", idMedecin);
    }

    @Override
    public List<Indisponibilite> findByMedecinAndPeriode(Long idMedecin, LocalDateTime debut, LocalDateTime fin) {
        if (idMedecin == null || debut == null || fin == null) return List.of();
        return find(SELECT_BASE + """
                 WHERE i.id_medecin = ? AND i.debut < ? AND i.fin > ?
                 ORDER BY i.debut
                """, idMedecin, ts(fin), ts(debut));
    }

    @Override
    public boolean existeChevauchement(Long idMedecin, LocalDateTime debut, LocalDateTime fin) {
        if (idMedecin == null || debut == null || fin == null) return false;
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection,
                    "SELECT 1 FROM indisponibilites WHERE id_medecin = ? AND debut < ? AND fin > ? LIMIT 1",
                    false, idMedecin, ts(fin), ts(debut));
            resultSet = statement.executeQuery();
            return resultSet.next();
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la vérification des indisponibilités", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public Indisponibilite save(Indisponibilite indisponibilite) {
        requireIndisponibilite(indisponibilite);
        var sql = "INSERT INTO indisponibilites (id_medecin, debut, fin, motif) VALUES (?, ?, ?, ?)";
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, true,
                    indisponibilite.getMedecin().getId(), ts(indisponibilite.getDebut()),
                    ts(indisponibilite.getFin()), indisponibilite.getMotif());
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout de l'indisponibilité", affectedRows);
            if (affectedRows == 0) throw new RepositoryException("Aucune indisponibilité n'a été ajoutée");

            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant d'indisponibilité");
            }
            indisponibilite.setIdIndisponibilite(generatedKeys.getLong(1));
            return indisponibilite;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'ajout de l'indisponibilité", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Indisponibilite indisponibilite) {
        if (indisponibilite == null || indisponibilite.getIdIndisponibilite() == null) return false;
        requireIndisponibilite(indisponibilite);
        return executeUpdate("""
                UPDATE indisponibilites SET id_medecin = ?, debut = ?, fin = ?, motif = ?
                WHERE id_indisponibilite = ?
                """, "Modification de l'indisponibilité",
                indisponibilite.getMedecin().getId(), ts(indisponibilite.getDebut()),
                ts(indisponibilite.getFin()), indisponibilite.getMotif(),
                indisponibilite.getIdIndisponibilite()) > 0;
    }

    @Override
    public boolean delete(Indisponibilite indisponibilite) {
        return indisponibilite != null && deleteById(indisponibilite.getIdIndisponibilite());
    }

    @Override
    public boolean deleteById(Long identity) {
        return identity != null && executeUpdate(
                "DELETE FROM indisponibilites WHERE id_indisponibilite = ?",
                "Suppression de l'indisponibilité", identity) > 0;
    }

    // ------------------------- méthodes privées -------------------------

    private List<Indisponibilite> find(String sql, Object... parameters) {
        var result = new ArrayList<Indisponibilite>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) result.add(RowMappers.toIndisponibilite(resultSet));
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des indisponibilités", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
        return result;
    }

    private int executeUpdate(String sql, String operation, Object... parameters) {
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows(operation, affectedRows);
            return affectedRows;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant : " + operation, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private static Timestamp ts(LocalDateTime dateTime) {
        return dateTime == null ? null : Timestamp.valueOf(dateTime);
    }

    private void requireIndisponibilite(Indisponibilite indisponibilite) {
        if (indisponibilite == null) throw new IllegalArgumentException("L'indisponibilité est obligatoire");
        if (indisponibilite.getMedecin() == null || indisponibilite.getMedecin().getId() == null) {
            throw new IllegalArgumentException("Le médecin de l'indisponibilité est obligatoire");
        }
        if (indisponibilite.getDebut() == null || indisponibilite.getFin() == null) {
            throw new IllegalArgumentException("Le début et la fin de l'indisponibilité sont obligatoires");
        }
    }
}