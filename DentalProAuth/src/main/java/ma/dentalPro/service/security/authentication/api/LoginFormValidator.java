package ma.dentalPro.service.security.authentication.api;

import java.util.Map;
import ma.dentalPro.dto.security.authentication.AuthRequest;

public interface LoginFormValidator {

    /**
     * Valide le login et le mot de passe avant toute consultation de la base.
     *
     * @param request données du formulaire de connexion
     * @return erreurs indexées par nom de champ, ou une map vide si valide
     */
    Map<String, String> validate(AuthRequest request);
}
