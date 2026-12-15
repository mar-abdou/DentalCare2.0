package ma.dentalPro.service.security.administration;

import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.administration.AccountStatistics;
import ma.dentalPro.dto.security.authentication.*;
import ma.dentalPro.repository.api.security.AccountStatisticsRepo;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.authorization.AccessDeniedException;
import ma.dentalPro.service.security.authorization.AuthorizationService;

public final class AdministrationService {
    public static final String DASHBOARD = "ADMIN_DASHBOARD_READ";
    public static final String PROFILE = "PROFILE_SELF_MANAGE";
    private final AuthService auth;
    private final AuthorizationService authorization;
    private final AccountStatisticsRepo statistics;

    public AdministrationService(AuthService auth, AccountStatisticsRepo statistics) {
        this.auth = auth;
        this.authorization = new AuthorizationService(auth);
        this.statistics = statistics;
    }

    // Une ancienne fenêtre ne doit jamais reprendre les droits d'une nouvelle connexion.
    public UserPrincipal checkSession(UserPrincipal expected) {
        var current = authorization.require(RoleType.ADMIN, DASHBOARD);
        if (expected == null || current.sessionStartedAt() == null || !current.id().equals(expected.id())
                || !current.sessionStartedAt().equals(expected.sessionStartedAt())) {
            throw new AccessDeniedException("Session remplacée. Veuillez vous reconnecter.");
        }
        return current;
    }

    public AccountStatistics dashboard(UserPrincipal expected) {
        synchronized (auth) {
            checkSession(expected);
            var data = statistics.load();
            checkSession(expected);
            return data;
        }
    }

    private void requireProfile(UserPrincipal expected) {
        if (!checkSession(expected).privileges().contains(PROFILE)) {
            throw new AccessDeniedException("Accès au profil refusé.");
        }
    }

    public UserProfileDto profile(UserPrincipal expected) {
        synchronized (auth) {
            requireProfile(expected);
            return auth.getCurrentProfile();
        }
    }

    public UserProfileDto saveProfile(UserPrincipal expected, UserProfileUpdateRequest request) {
        synchronized (auth) {
            requireProfile(expected);
            return auth.updateCurrentProfile(request);
        }
    }

    public void changePassword(UserPrincipal expected, PasswordChangeRequest request) {
        synchronized (auth) {
            requireProfile(expected);
            auth.changePassword(request);
        }
    }
}
