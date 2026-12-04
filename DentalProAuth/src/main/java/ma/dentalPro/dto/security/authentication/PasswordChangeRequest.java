package ma.dentalPro.dto.security.authentication;

/** Données nécessaires à un changement sécurisé du mot de passe. */
public record PasswordChangeRequest(String oldPassword, String newPassword,
                                    String newPasswordConfirmation) { }
