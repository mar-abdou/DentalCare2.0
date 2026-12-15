package ma.dentalPro.ui.modules.administration;

import java.time.Duration;
import java.time.LocalDateTime;
import java.awt.Window;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.Timer;
import ma.dentalPro.dto.security.authentication.*;
import ma.dentalPro.service.security.administration.AdministrationService;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.authorization.AccessDeniedException;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.ui.modules.authentication.controller.impl.BackgroundTask;
import ma.dentalPro.ui.modules.authentication.view.CurrentUserProfilePanel;
import ma.dentalPro.ui.modules.authentication.view.PasswordChangeDialog;
import ma.dentalPro.ui.view.palette.Theme;

public final class AdministrationController {
    enum Page {
        HOME("Tableau de bord", Theme.Symbol.HOME),
        USERS("Utilisateurs", Theme.Symbol.SEX),
        ROLES("Rôles et permissions", Theme.Symbol.INSURANCE),
        OFFICE("Configuration du cabinet", Theme.Symbol.SETTINGS),
        PROFILE("Mon profil", Theme.Symbol.PROFILE);

        final String title;
        final Theme.Symbol icon;
        Page(String title, Theme.Symbol icon) {
            this.title = title;
            this.icon = icon;
        }
    }

    private final AdministrationService service;
    private final UserPrincipal session;
    private final Consumer<String> returnToLogin;
    private final Timer monitor = new Timer(30_000, event -> verify());
    private final Timer expiry = new Timer(0, event -> finish("Session expirée. Veuillez vous reconnecter."));
    private AdministrationWorkspace view;
    private boolean closed;
    private boolean loading;
    private boolean checking;

    public AdministrationController(AdministrationService service, UserPrincipal session, Consumer<String> returnToLogin) {
        this.service = service;
        this.session = session;
        this.returnToLogin = returnToLogin;
    }

    public void open(Window login) {
        run(() -> service.checkSession(session), current -> {
            if (!login.isDisplayable()) {
                finish(null);
                return;
            }
            var deadline = current.sessionStartedAt().plus(AuthService.SESSION_TIMEOUT);
            long remaining = Duration.between(LocalDateTime.now(), deadline).toMillis();
            if (remaining <= 0) {
                finish("Session expirée. Veuillez vous reconnecter.");
                return;
            }
            view = new AdministrationWorkspace(current, this::navigate, () -> finish(null));
            expiry.setRepeats(false);
            expiry.setInitialDelay((int) Math.min(remaining, AuthService.SESSION_TIMEOUT.toMillis()));
            expiry.start();
            monitor.start();
            login.dispose();
            view.setVisible(true);
            navigate(Page.HOME);
        });
    }

    private void navigate(Page page) {
        if (closed || loading) return;
        switch (page) {
            case HOME, USERS -> run(() -> service.dashboard(session), data -> view.showAccounts(page, data));
            case ROLES, OFFICE -> run(() -> service.checkSession(session), user -> view.showSection(page, user));
            case PROFILE -> run(() -> service.profile(session), this::showProfile);
        }
    }

    private void showProfile(UserProfileDto profile) {
        view.showProfile(new CurrentUserProfilePanel(profile, this::save, () ->
                PasswordChangeDialog.show(view, request -> service.changePassword(session, request),
                        () -> finish("Accès révoqué. Veuillez vous reconnecter."))));
    }

    private void save(UserProfileUpdateRequest request) {
        run(() -> service.saveProfile(session, request), profile -> {
            showProfile(profile);
            run(() -> service.checkSession(session), user -> {
                view.updateIdentity(user);
                view.status("Profil mis à jour.");
            });
        });
    }

    private void verify() {
        if (closed || checking || loading) return;
        checking = true;
        BackgroundTask.run(() -> service.checkSession(session), user -> checking = false,
                error -> finish("La session est terminée. Veuillez vous reconnecter."));
    }

    private <T> void run(Supplier<T> work, Consumer<T> display) {
        if (closed || loading) return;
        loading = true;
        if (view != null) view.status("Chargement…");
        BackgroundTask.run(work, result -> {
            if (closed) return;
            loading = false;
            if (view != null) view.status(" ");
            display.accept(result);
        }, error -> {
            if (closed) return;
            loading = false;
            String message = error instanceof ServiceException ? error.getMessage()
                    : "Chargement impossible. Sélectionnez la rubrique pour réessayer.";
            if (view == null || error instanceof AccessDeniedException) finish(message);
            else view.error(message);
        });
    }

    private void finish(String message) {
        if (closed) return;
        closed = true;
        monitor.stop();
        expiry.stop();
        if (view != null) view.dispose();
        returnToLogin.accept(message);
    }
}
