package ma.dentalPro.service.security.authentication.api;

public interface PasswordEncoder {

    /**
     * Produit une représentation sécurisée et non réversible du mot de passe.
     *
     * @param rawPassword mot de passe en clair
     * @return mot de passe encodé prêt à être stocké
     */
    String encode(CharSequence rawPassword);

    /**
     * Compare un mot de passe en clair avec une valeur encodée.
     *
     * @param rawPassword mot de passe fourni par l'utilisateur
     * @param encodedPassword hash enregistré en base
     * @return {@code true} si le mot de passe correspond au hash
     */
    boolean matches(CharSequence rawPassword, String encodedPassword);
}
