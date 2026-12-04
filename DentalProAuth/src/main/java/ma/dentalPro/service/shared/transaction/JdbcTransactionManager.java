package ma.dentalPro.service.shared.transaction;

import java.sql.Connection;
import java.sql.SQLException;
import ma.dentalPro.service.shared.exception.ServiceException;

/**
 * Exécute plusieurs opérations JDBC avec la même connexion et garantit
 * commit, rollback et restauration de l'auto-commit.
 */
public class JdbcTransactionManager {

    private final Connection connection;

    public JdbcTransactionManager(Connection connection) {
        if (connection == null) throw new ServiceException("La connexion JDBC est obligatoire");
        this.connection = connection;
    }

    public <T> T execute(TransactionCallback<T> callback) {
        if (callback == null) throw new ServiceException("Le traitement transactionnel est obligatoire");

        boolean transactionLocale = false;
        try {
            if (connection.getAutoCommit()) {
                connection.setAutoCommit(false);
                transactionLocale = true;
            }

            var result = callback.execute();
            if (transactionLocale) connection.commit();
            return result;
        } catch (Exception exception) {
            rollback(transactionLocale, exception);
            if (exception instanceof ServiceException serviceException) throw serviceException;
            throw new ServiceException("Échec de la transaction JDBC", exception);
        } finally {
            restoreAutoCommit(transactionLocale);
        }
    }

    private void rollback(boolean transactionLocale, Exception originalException) {
        if (!transactionLocale) return;
        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            originalException.addSuppressed(rollbackException);
        }
    }

    private void restoreAutoCommit(boolean transactionLocale) {
        if (!transactionLocale) return;
        try {
            connection.setAutoCommit(true);
        } catch (SQLException exception) {
            throw new ServiceException("Impossible de restaurer l'auto-commit JDBC", exception);
        }
    }
}
