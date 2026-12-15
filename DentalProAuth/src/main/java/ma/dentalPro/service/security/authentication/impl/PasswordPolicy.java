package ma.dentalPro.service.security.authentication.impl;

import java.nio.charset.StandardCharsets;

final class PasswordPolicy {
    private static final int LOGIN_MAX_CHARS = 128;
    private static final int NEW_PASSWORD_MIN_CHARS = 8;
    private static final int BCRYPT_MAX_BYTES = 72;

    private PasswordPolicy() {}

    static String validateLoginPassword(String password) {
        if (password == null || password.isBlank()) {
            return "Mot de passe est obligatoire.";
        }
        if (password.length() > LOGIN_MAX_CHARS) {
            return "Mot de passe est trop long (max " + LOGIN_MAX_CHARS + ").";
        }
        return null;
    }

    static String validateNewPassword(String login, String password) {
        var inputError = validateLoginPassword(password);
        if (inputError != null) return inputError;
        if (password.codePointCount(0, password.length()) < NEW_PASSWORD_MIN_CHARS) {
            return "Le nouveau mot de passe doit contenir au moins " + NEW_PASSWORD_MIN_CHARS + " caractères.";
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            return "Le nouveau mot de passe est trop long (max " + BCRYPT_MAX_BYTES + " octets en UTF-8).";
        }
        if (password.codePoints().anyMatch(Character::isISOControl)) {
            return "Mot de passe contient des caractères invalides.";
        }
        if (password.equals(login)) {
            return "Login et mot de passe ne doivent pas être identiques.";
        }
        if (password.codePoints().noneMatch(Character::isUpperCase)) {
            return "Mot de passe doit contenir au moins une majuscule.";
        }
        if (password.codePoints().noneMatch(Character::isLowerCase)) {
            return "Mot de passe doit contenir au moins une minuscule.";
        }
        if (password.codePoints().noneMatch(Character::isDigit)) {
            return "Mot de passe doit contenir au moins un chiffre.";
        }
        if (password.codePoints().noneMatch(c -> !Character.isLetterOrDigit(c) && !Character.isWhitespace(c))) {
            return "Mot de passe doit contenir au moins un caractère spécial.";
        }
        return null;
    }
}
