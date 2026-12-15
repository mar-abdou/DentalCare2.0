package ma.dentalPro.service.security.authorization;

import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.security.authentication.api.AuthService;

/** L'identité provient exclusivement de la session revérifiée par AuthService. */
public final class AuthorizationService {
    private final AuthService auth;

    public AuthorizationService(AuthService auth) {
        this.auth = auth;
    }

    public UserPrincipal require(RoleType role, String privilege) {
        var user = auth.getCurrentPrincipal();
        if (user == null) {
            throw new AccessDeniedException("Session expirée ou révoquée. Veuillez vous reconnecter.");
        }
        if (role == null || user.role() != role || privilege == null || privilege.isBlank()
                || user.privileges() == null || !user.privileges().contains(privilege)) {
            throw new AccessDeniedException("Accès refusé. Les droits requis sont absents.");
        }
        return user;
    }
}
