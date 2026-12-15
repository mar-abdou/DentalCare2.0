package ma.dentalPro.ui.modules.authentication.controller.impl;

import lombok.Getter;
import lombok.Setter;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.AuthRequest;
import ma.dentalPro.dto.security.authentication.AuthResult;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.administration.AdministrationService;
import ma.dentalPro.ui.modules.administration.AdministrationController;
import ma.dentalPro.service.security.authentication.impl.PasswordRecoveryService;
import ma.dentalPro.ui.modules.authentication.view.PasswordRecoveryDialog;
import ma.dentalPro.shared.consoleLog.ConsoleLogger;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.authentication.view.LoginUI;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.ui.view.palette.alert.Alert;


@Getter @Setter
public class LoginControllerImpl implements LoginController {

   private final AuthService service;
   private final PatientController patientController;

   private LoginUI view;
   private PasswordRecoveryService recoveryService;
   private AdministrationService administrationService;
   private boolean signingIn;

    public LoginControllerImpl(AuthService service, PatientController patientController) {
        this.service = service;
        this.patientController = patientController;
    }

    @Override
    public void showLoginView() {
        ConsoleLogger.info("Call for Login View...");

        if (view == null || !view.isDisplayable()) {
            view = new LoginUI(this);
            if (recoveryService != null) {
                view.enableRecovery(() -> new PasswordRecoveryController(recoveryService,
                        new PasswordRecoveryDialog(view)).open());
            }
        }
        view.clearErrors();
        view.setVisible(true);
    }

    @Override
    public void onLoginRequested(String login, String password) {

        String lg = (login == null) ? "" : login.trim();
        String pw = (password == null) ? "" : password;

        if (signingIn) return;
        signingIn = true;
        var form = view;
        form.setSigningIn(true);
        BackgroundTask.run(() -> service.authenticate(new AuthRequest(lg, pw)), result -> {
            signingIn = false;
            form.setSigningIn(false);
            if (form != view || !form.isDisplayable()) {
                service.logout();
                return;
            }
            completeLogin(result);
        }, error -> {
            signingIn = false;
            form.setSigningIn(false);
            service.logout();
            form.showGlobalError("Connexion impossible. Veuillez réessayer.");
        });
    }

    private void completeLogin(AuthResult result) {

        // 1 - erreurs de validation (formulaire)
        if (!result.getFieldErrors().isEmpty()) {
            view.showFieldErrors(result.getFieldErrors());
            return;
        }

        // 2 - échec métier (user inexistant / mdp incorrect)
        if (!result.isSuccess() || result.getPrincipal() == null) {
            view.showGlobalError(result.getMessage());
            return;
        }

        // 3 - succès

        UserPrincipal principal = result.getPrincipal();
        view.rememberSuccessfulLogin(principal.login());

        if (principal.role() != RoleType.ADMIN) {
            Alert.success(view, "Bienvenue " + principal.nom());
        }
        onLoginSuccess(principal);

    }

    @Override
    public void onCancelRequested() {
        if (Alert.confirm(view, "Voulez-vous quitter DentalPro ?")) view.dispose();
    }

    @Override
    public void onLoginSuccess(UserPrincipal principal) {

        if (principal != null && principal.role() == RoleType.ADMIN && administrationService != null) {
            view.setSigningIn(true);
            new AdministrationController(administrationService, principal, message -> {
                BackgroundTask.run(() -> {
                    service.logout();
                    return true;
                }, ignored -> displayLogin(message), error -> displayLogin("Fin de session impossible."));
            }).open(view);
        } else if (principal != null && (principal.role() == RoleType.MEDECIN
                || principal.role() == RoleType.SECRETAIRE)) {
            view.dispose();
            patientController.showPatients(principal);
        } else {
            returnToLogin("Accès refusé. Vérifiez vos autorisations.");
        }
    }

    private void returnToLogin(String message) {
        service.logout();
        displayLogin(message);
    }

    private void displayLogin(String message) {
        showLoginView();
        view.setSigningIn(false);
        if (message != null) view.showGlobalError(message);
    }
}
