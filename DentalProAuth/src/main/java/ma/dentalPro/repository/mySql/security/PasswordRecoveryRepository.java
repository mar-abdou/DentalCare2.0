package ma.dentalPro.repository.mySql.security;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;
import java.util.function.Function;
import ma.dentalPro.repository.api.security.PasswordRecoveryRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.repository.api.security.UserRepo;

/** Each operation owns its connection and locks the user before the recovery row. */
public final class PasswordRecoveryRepository implements PasswordRecoveryRepo {
    private final Supplier<Connection> connections;

    public PasswordRecoveryRepository(Supplier<Connection> connections) {
        this.connections = connections;
    }

    @Override public <T> T withLockedAccount(String email, Function<LockedAccount, T> operation) {
        try (var connection = connections.get()) {
            connection.setAutoCommit(false);
            try {
                var account = lock(connection, email);
                T result = operation.apply(account);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                connection.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw JdbcUtil.dataAccessException("Service de récupération indisponible", ex);
        }
    }

    private Account lock(Connection connection, String email) throws SQLException {
        String sql = """
                SELECT id_utilisateur, email, login, mot_de_passe
                FROM utilisateurs WHERE email = ? FOR UPDATE
                """;
        try (var query = JdbcUtil.prepareStatement(connection, sql, false, email);
             var row = query.executeQuery()) {
            if (!row.next()) return null;
            long id = row.getLong("id_utilisateur");
            var users = new UserRepoImpl(connection);
            if (!users.isActive(id)) return null;
            return new Account(connection, users, id, row.getString("email"), row.getString("login"),
                    row.getString("mot_de_passe"), databaseTime(connection));
        }
    }

    // Read the database clock after acquiring the lock, including time spent waiting for another client.
    private long databaseTime(Connection connection) throws SQLException {
        try (var query = connection.createStatement(); var row = query.executeQuery("SELECT UNIX_TIMESTAMP()")) {
            row.next();
            return row.getLong(1);
        }
    }

    /** Valid only inside withLockedAccount. All writes commit or roll back together. */
    private record Account(Connection connection, UserRepo users, long id, String email, String login,
                           String passwordHash, long now) implements LockedAccount {
        @Override public Challenge challenge() {
            String sql = "SELECT * FROM password_recovery WHERE id_utilisateur = ? FOR UPDATE";
            try (var query = JdbcUtil.prepareStatement(connection, sql, false, id);
                 var row = query.executeQuery()) {
                if (!row.next()) return null;
                return new Challenge(row.getBytes("account_binding"), row.getString("code_hash"),
                        row.getBytes("grant_hash"), row.getLong("expires_at"), row.getInt("attempts_left"));
            } catch (SQLException ex) {
                throw JdbcUtil.dataAccessException("Lecture de la demande impossible", ex);
            }
        }

        @Override public void issue(boolean existing, byte[] binding, String hash, long expiry, int attempts) {
            String sql = existing ? """
                    UPDATE password_recovery SET account_binding=?, code_hash=?, expires_at=?,
                        attempts_left=?, grant_hash=NULL WHERE id_utilisateur=?
                    """ : """
                    INSERT INTO password_recovery (account_binding,code_hash,expires_at,attempts_left,id_utilisateur)
                    VALUES (?,?,?,?,?)
                    """;
            execute(sql, binding, hash, expiry, attempts, id);
        }

        @Override public void failedAttempt() {
            execute("UPDATE password_recovery SET attempts_left=attempts_left-1 WHERE id_utilisateur=?", id);
        }

        @Override public void replaceCodeWithGrant(byte[] grantHash) {
            execute("UPDATE password_recovery SET code_hash=NULL, attempts_left=0, grant_hash=? WHERE id_utilisateur=?",
                    grantHash, id);
        }

        @Override public boolean replacePassword(String hash) {
            return users.updatePassword(id, passwordHash, hash);
        }

        private void execute(String sql, Object... values) {
            try (var query = JdbcUtil.prepareStatement(connection, sql, false, values)) {
                if (query.executeUpdate() != 1) throw new SQLException("Écriture de récupération incomplète");
            } catch (SQLException ex) {
                throw JdbcUtil.dataAccessException("Mise à jour de la demande impossible", ex);
            }
        }
    }
}
