package ma.dentalPro.service.security.authentication.impl;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import ma.dentalPro.dto.security.authentication.AuthRequest;
import ma.dentalPro.service.security.authentication.api.LoginFormValidator;
import ma.dentalPro.shared.consoleLog.ConsoleLogger;

public class LoginFormValidatorImpl implements LoginFormValidator {

    // Choisis une politique réaliste (à adapter selon ton besoin)
    private static final int LOGIN_MIN = 3;
    private static final int LOGIN_MAX = 60;

    // Optionnel : si tu acceptes email OU username
    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    // username: lettres/chiffres/._- (pas d'espaces)
    private static final Pattern USERNAME =
            Pattern.compile("^[A-Za-z0-9._-]+$");

    /**
     * Contrôle la présence, la taille, le format et la cohérence des
     * identifiants avant de lancer l'authentification.
     *
     * @param request données reçues du formulaire de connexion
     * @return erreurs associées à {@code login}, {@code password} ou
     *         {@code _global}; map vide lorsque le formulaire est valide
     */
    @Override
    public Map<String, String> validate(AuthRequest request) {

        ConsoleLogger.info("Call for Form Validation Service ...");
        Map<String, String> errors = new LinkedHashMap<>();

        // 1) Request null => erreur globale (ou throw, mais tu as demandé map)
        if (request == null) {
            errors.put("_global", "Formulaire invalide (requête null).");
            return errors;
        }

        String login = normalize(request.login());

        // 2) LOGIN validations
        if (login == null || login.isEmpty()) {
            errors.put("login", "Login est obligatoire.");
        } else {
            if (login.length() < LOGIN_MIN) {
                errors.put("login", "Login doit contenir au moins " + LOGIN_MIN + " caractères.");
            } else if (login.length() > LOGIN_MAX) {
                errors.put("login", "Login ne doit pas dépasser " + LOGIN_MAX + " caractères.");
            } else if (containsControlChars(login)) {
                errors.put("login", "Login contient des caractères invalides.");
            } else if (login.contains(" ")) {
                errors.put("login", "Login ne doit pas contenir d'espaces.");
            } else {
                // Si tu veux accepter email OU username :
                boolean isEmail = EMAIL.matcher(login).matches();
                boolean isUsername = USERNAME.matcher(login).matches();

                if (!isEmail && !isUsername) {
                    errors.put("login", "Login invalide : utilisez un email ou un identifiant (lettres/chiffres/._-).");
                }
            }
        }

        // Les règles de création de mot de passe ne bloquent pas les comptes existants.
        var passwordError = PasswordPolicy.validateLoginPassword(request.password());
        if (passwordError != null) errors.put("password", passwordError);

        return errors;
    }

    /**
     * Supprime les espaces périphériques d'une chaîne nullable.
     */
    private String normalize(String s) {
        return (s == null) ? null : s.trim();
    }

    /**
     * Détecte les caractères de contrôle non autorisés dans une saisie.
     */
    private boolean containsControlChars(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (Character.isISOControl(s.charAt(i))) return true;
        }
        return false;
    }

}
