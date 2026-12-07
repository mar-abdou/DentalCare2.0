package ma.dentalPro.repository.mySql.agenda;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.domain.agenda.RendezVous;
import ma.dentalPro.domain.enums.StatutRdv;
import ma.dentalPro.domain.users.Medecin;
import ma.dentalPro.repository.api.agenda.RendezVousRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.repository.jdbc.RowMappers;
import ma.dentalPro.shared.RepositoryException;

/** Implémentation JDBC/MySQL du repository des rendez-vous. */
public class RendezVousRepoImpl implements RendezVousRepo {

    /** Requête de base : le RDV avec le nom du patient et du médecin (aucune donnée clinique). */
    private static final String SELECT_BASE = """
            SELECT r.id_rdv, r.id_dossier, r.id_medecin, r.debut, r.fin, r.motif,
                   r.statut, r.heure_arrivee,
                   d.numero_dossier,
                   p.id_patient, p.nom AS patient_nom, p.prenom AS patient_prenom,
                   p.telephone AS patient_telephone,
                   u.nom AS medecin_nom, u.prenom AS medecin_prenom
            FROM rendez_vous r
            JOIN dossiers_medicaux d ON d.id_dossier = r.id_dossier
            JOIN patients p ON p.id_patient = d.id_patient
            JOIN utilisateurs u ON u.id_utilisateur = r.id_medecin
            """;

    /** Doit rester identique à StatutRdv.estActif(). */
    private static final String STATUTS_ACTIFS = "('PLANIFIE','CONFIRME','ARRIVE','EN_COURS')";

    private final Connection connection;

    public RendezVousRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<RendezVous> findAll() {
        return find(SELECT_BASE + " ORDER BY r.debut, r.id_rdv");
    }

    @Override
    public RendezVous findById(Long identity) {
        if (identity == null) return null;
        var result = find(SELECT_BASE + " WHERE r.id_rdv = ?", identity);
        return result.isEmpty() ? null : result.getFirst();
    }

    @Override
    public List<RendezVous> findByMedecinAndPeriode(Long idMedecin, LocalDateTime debut, LocalDateTime fin) {
        if (idMedecin == null || debut == null || fin == null) return List.of();
        return find(SELECT_BASE + """
                 WHERE r.id_medecin = ? AND r.debut < ? AND r.fin > ?
                 ORDER BY r.debut, r.id_rdv
                """, idMedecin, ts(fin), ts(debut));
    }

    @Override
    public List<RendezVous> findActifsChevauchant(Long idMedecin, LocalDateTime debut, LocalDateTime fin) {
        if (idMedecin == null || debut == null || fin == null) return List.of();
        return find(SELECT_BASE + " WHERE r.id_medecin = ? AND r.statut IN " + STATUTS_ACTIFS + """
                 AND r.debut < ? AND r.fin > ?
                 ORDER BY r.debut, r.id_rdv
                """, idMedecin, ts(fin), ts(debut));
    }

    @Override
    public boolean existeConflit(Long idMedecin, LocalDateTime debut, LocalDateTime fin, Long idRdvIgnore) {
        var sql = "SELECT 1 FROM rendez_vous WHERE id_medecin = ? AND statut IN " + STATUTS_ACTIFS
                + " AND debut < ? AND fin > ? AND id_rdv <> ? LIMIT 1";
        // -1 : aucun RDV n'est ignoré (les identifiants commencent à 1)
        return exists(sql, "la vérification des conflits de rendez-vous",
                idMedecin, ts(fin), ts(debut), idRdvIgnore == null ? -1L : idRdvIgnore);
    }

    @Override
    public List<RendezVous> findFileAttente(Long idMedecin, LocalDate jour) {
        if (idMedecin == null || jour == null) return List.of();
        return find(SELECT_BASE + """
                 WHERE r.id_medecin = ? AND r.statut = 'ARRIVE'
                   AND r.debut >= ? AND r.debut < ?
                 ORDER BY r.heure_arrivee, r.id_rdv
                """, idMedecin, ts(jour.atStartOfDay()), ts(jour.plusDays(1).atStartOfDay()));
    }

    @Override
    public RendezVous save(RendezVous rdv) {
        requireRdv(rdv);
        var sql = """
                INSERT INTO rendez_vous (id_dossier, id_medecin, debut, fin, motif, statut, heure_arrivee)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, true,
                    rdv.getDossier().getIdDossier(), rdv.getMedecin().getId(),
                    ts(rdv.getDebut()), ts(rdv.getFin()), rdv.getMotif(),
                    rdv.getStatut().name(), ts(rdv.getHeureArrivee()));
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout du rendez-vous", affectedRows);
            if (affectedRows == 0) throw new RepositoryException("Aucun rendez-vous n'a été ajouté");

            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant de rendez-vous");
            }
            rdv.setIdRdv(generatedKeys.getLong(1));
            return rdv;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'ajout du rendez-vous", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(RendezVous rdv) {
        if (rdv == null || rdv.getIdRdv() == null) return false;
        requireRdv(rdv);
        return executeUpdate("""
                UPDATE rendez_vous
                SET id_medecin = ?, debut = ?, fin = ?, motif = ?, statut = ?, heure_arrivee = ?
                WHERE id_rdv = ?
                """, "Modification du rendez-vous",
                rdv.getMedecin().getId(), ts(rdv.getDebut()), ts(rdv.getFin()), rdv.getMotif(),
                rdv.getStatut().name(), ts(rdv.getHeureArrivee()), rdv.getIdRdv()) > 0;
    }

    @Override
    public boolean updateStatut(Long idRdv, StatutRdv statut, LocalDateTime heureArrivee) {
        if (idRdv == null || statut == null) return false;
        return executeUpdate(
                "UPDATE rendez_vous SET statut = ?, heure_arrivee = ? WHERE id_rdv = ?",
                "Changement de statut du rendez-vous",
                statut.name(), ts(heureArrivee), idRdv) > 0;
    }

    @Override
    public boolean delete(RendezVous rdv) {
        return rdv != null && deleteById(rdv.getIdRdv());
    }

    @Override
    public boolean deleteById(Long identity) {
        return identity != null && executeUpdate(
                "DELETE FROM rendez_vous WHERE id_rdv = ?", "Suppression du rendez-vous", identity) > 0;
    }

    @Override
    public boolean verrouillerMedecin(Long idMedecin) {
        if (idMedecin == null) return false;
        return exists("SELECT id_utilisateur FROM medecins WHERE id_utilisateur = ? FOR UPDATE",
                "le verrouillage du médecin", idMedecin);
    }

    @Override
    public List<Medecin> findMedecins() {
        var medecins = new ArrayList<Medecin>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, """
                    SELECT m.id_utilisateur, u.nom, u.prenom
                    FROM medecins m
                    JOIN utilisateurs u ON u.id_utilisateur = m.id_utilisateur
                    ORDER BY u.nom, u.prenom
                    """, false);
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                var medecin = new Medecin();
                medecin.setId(resultSet.getLong("id_utilisateur"));
                medecin.setNom(resultSet.getString("nom"));
                medecin.setPrenom(resultSet.getString("prenom"));
                medecins.add(medecin);
            }
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des médecins", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
        return medecins;
    }

    // ------------------------- méthodes privées -------------------------

    private List<RendezVous> find(String sql, Object... parameters) {
        var result = new ArrayList<RendezVous>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) result.add(RowMappers.toRendezVous(resultSet));
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des rendez-vous", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
        return result;
    }

    private boolean exists(String sql, String operation, Object... parameters) {
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            return resultSet.next();
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant " + operation, e);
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
            throw JdbcUtil.dataAccessException("Erreur pendant : " + operation, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private static Timestamp ts(LocalDateTime dateTime) {
        return dateTime == null ? null : Timestamp.valueOf(dateTime);
    }

    private void requireRdv(RendezVous rdv) {
        if (rdv == null) throw new IllegalArgumentException("Le rendez-vous est obligatoire");
        if (rdv.getDossier() == null || rdv.getDossier().getIdDossier() == null) {
            throw new IllegalArgumentException("Le dossier du rendez-vous est obligatoire");
        }
        if (rdv.getMedecin() == null || rdv.getMedecin().getId() == null) {
            throw new IllegalArgumentException("Le médecin du rendez-vous est obligatoire");
        }
        if (rdv.getDebut() == null || rdv.getFin() == null) {
            throw new IllegalArgumentException("Le début et la fin du rendez-vous sont obligatoires");
        }
        if (rdv.getStatut() == null) {
            throw new IllegalArgumentException("Le statut du rendez-vous est obligatoire");
        }
    }
}