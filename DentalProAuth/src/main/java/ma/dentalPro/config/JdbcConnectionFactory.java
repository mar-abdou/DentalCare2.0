package ma.dentalPro.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Crée la connexion JDBC à partir des paramètres de application.properties.
 */
public final class JdbcConnectionFactory {

    private JdbcConnectionFactory() {}

    public static Connection createConnection(Properties properties) {
        var driver      = getRequiredProperty(properties, "dataSource.driver");
        var url         = getRequiredProperty(properties, "dataSource.url");
        var user        = getRequiredProperty(properties, "dataSource.user");
        var password    = getRequiredProperty(properties, "dataSource.pass");

        try {
            Class.forName(driver);
            var session = DriverManager.getConnection(url, user, password);
            System.out.println("Connexion à la base de données réussie : " + url);
            return session;
        }
        catch (ClassNotFoundException e) {
            throw new IllegalStateException(
                    "Pilote JDBC introuvable : " + driver
                            + ". Vérifiez dataSource.driver et les dépendances du JAR.", e);
        }
        catch (SQLException e) {
            throw new IllegalStateException(connectionErrorMessage(url, user, e), e);
        }
    }

    private static String connectionErrorMessage(String url, String user, SQLException error) {
        return switch (error.getErrorCode()) {
            case 1049 -> "La base de données indiquée dans dataSource.url n’existe pas : " + url;
            case 1045 -> "MySQL a refusé l’utilisateur « " + user
                    + " ». Vérifiez dataSource.user et dataSource.pass.";
            case 1044 -> "L’utilisateur « " + user
                    + " » n’a pas les droits nécessaires sur la base demandée.";
            default -> "Connexion MySQL impossible. Vérifiez que le serveur est démarré, "
                    + "que dataSource.url est correcte et que le port est accessible.\n\n"
                    + "Adresse : " + url + "\nDétail technique : " + error.getMessage();
        };
    }

    // fonction pour verification de la valeur de la propriété
    private static String getRequiredProperty(Properties properties, String key) {
        var value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Propriété JDBC obligatoire absente : " + key);
        }
        return value.trim();
    }
}
