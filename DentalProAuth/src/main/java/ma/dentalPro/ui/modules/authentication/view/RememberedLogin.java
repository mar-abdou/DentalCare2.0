package ma.dentalPro.ui.modules.authentication.view;

import java.util.function.Supplier;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import ma.dentalPro.shared.consoleLog.ConsoleLogger;

/** Préférence locale de l'écran de connexion, indépendante de la session. */
final class RememberedLogin {
    private static final String USERNAME = "lastSuccessfulLogin";
    private static final String REMEMBER = "rememberMe";
    private final Supplier<Preferences> preferences;

    RememberedLogin(Supplier<Preferences> preferences) {
        this.preferences = preferences;
    }

    String read() {
        try {
            Preferences node = preferences.get();
            return node.getBoolean(REMEMBER, false) ? node.get(USERNAME, "") : "";
        } catch (SecurityException | IllegalStateException ex) {
            ConsoleLogger.warn("Lecture de l'identifiant mémorisé indisponible.");
            return "";
        }
    }

    void save(String username) {
        if (username != null && !username.isBlank()) {
            update(username.trim());
        }
    }

    boolean forget() {
        return update("");
    }

    private boolean update(String username) {
        try {
            Preferences node = preferences.get();
            if (username.isEmpty()) {
                node.remove(REMEMBER);
                node.remove(USERNAME);
            } else {
                node.put(USERNAME, username);
                node.putBoolean(REMEMBER, true);
            }
            node.flush();
            return true;
        } catch (BackingStoreException | SecurityException | IllegalStateException | IllegalArgumentException ex) {
            ConsoleLogger.warn("Enregistrement de la préférence de connexion indisponible.");
            return false;
        }
    }
}
