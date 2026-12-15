package ma.dentalPro.ui.modules.authentication.view;

import java.awt.*;
import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.prefs.Preferences;
import java.util.stream.Stream;
import javax.swing.*;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.administration.AccountStatistics;
import ma.dentalPro.dto.security.authentication.*;
import ma.dentalPro.service.security.administration.AdministrationService;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.ui.modules.authentication.controller.impl.LoginControllerImpl;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import static org.junit.jupiter.api.Assertions.*;

class AdministrationRoutingTest {
    private final AtomicReference<UserPrincipal> patientRoute = new AtomicReference<>();
    private final SessionStub session = new SessionStub();
    private LoginControllerImpl login;
    private Preferences preferences;

    @BeforeEach void prepare() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        preferences = Preferences.userRoot().node("dentalpro-routing-" + UUID.randomUUID());
        var patients = (PatientController) Proxy.newProxyInstance(PatientController.class.getClassLoader(),
                new Class<?>[]{PatientController.class}, (proxy, method, args) -> {
                    if (!method.getName().equals("showPatients")) throw new AssertionError(method);
                    patientRoute.set((UserPrincipal) args[0]);
                    return null;
                });
        login = new LoginControllerImpl(session, patients);
        login.setAdministrationService(new AdministrationService(session, () -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            return new AccountStatistics(1, 0, List.of(new AccountStatistics.RoleCount(RoleType.ADMIN, 1, 0)));
        }));
        edt(() -> {
            var form = new LoginUI(login, new RememberedLogin(() -> preferences));
            login.setView(form);
            form.setVisible(true);
            return null;
        });
    }

    @AfterEach void cleanUp() throws Exception {
        if (preferences == null) return;
        edt(() -> {
            var frame = workspace();
            if (frame != null) button(frame, "Déconnexion").doClick();
            login.getView().dispose();
            return null;
        });
        preferences.removeNode();
    }

    @Test void adminSignInNavigatesAndLogoutReturnsToLogin() throws Exception {
        signIn(true);
        await(() -> workspace() != null && containsLabel(workspace(), "Total des comptes"));
        assertNull(patientRoute.get());
        edt(() -> {
            assertFalse(login.getView().isShowing());
            button(workspace(), "Utilisateurs").doClick();
            return null;
        });
        await(() -> containsLabel(workspace(), "Utilisateurs"));
        edt(() -> {
            button(workspace(), "Déconnexion").doClick();
            return null;
        });
        await(() -> workspace() == null && login.getView().isShowing() && session.current == null);
        assertNull(patientRoute.get());
    }

    @Test void missingGrantLeavesNoSessionOrWorkspace() throws Exception {
        signIn(false);
        await(() -> session.loggedOut && login.getView().isShowing()
                && login.getView().getRootPane().getDefaultButton().isEnabled());
        assertNull(session.current);
        assertNull(edt(this::workspace));
        assertNull(patientRoute.get());
    }

    @Test void revokedSessionOnRefreshClosesWorkspace() throws Exception {
        signIn(true);
        await(() -> workspace() != null && containsLabel(workspace(), "Total des comptes"));
        session.current = null;
        edt(() -> {
            button(workspace(), "Actualiser").doClick();
            return null;
        });
        await(() -> session.loggedOut && workspace() == null && login.getView().isShowing());
    }

    @ParameterizedTest @EnumSource(value = RoleType.class, names = {"MEDECIN", "SECRETAIRE"})
    void clinicalRolesKeepTheirPatientRoute(RoleType role) throws Exception {
        var principal = session.principal(role);
        edt(() -> {
            session.current = principal;
            login.onLoginSuccess(principal);
            assertNull(workspace());
            return null;
        });
        assertSame(principal, patientRoute.get());
    }

    private void signIn(boolean permitted) throws Exception {
        session.permitted = permitted;
        edt(() -> {
            login.onLoginRequested("admin.test", "example");
            return null;
        });
    }

    private JFrame workspace() {
        return Stream.of(Frame.getFrames()).filter(JFrame.class::isInstance).map(JFrame.class::cast)
                .filter(frame -> frame.isShowing() && frame.getTitle().equals("DentalPro — Administration"))
                .findFirst().orElse(null);
    }

    private static JButton button(Container root, String text) {
        return descendants(root).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(b -> text.equals(b.getText())).findFirst().orElseThrow();
    }

    private static boolean containsLabel(Container root, String text) {
        return descendants(root).anyMatch(child -> child instanceof JLabel label && text.equals(label.getText()));
    }

    private static Stream<Component> descendants(Container root) {
        return Stream.of(root.getComponents()).flatMap(child -> child instanceof Container nested
                ? Stream.concat(Stream.of(child), descendants(nested)) : Stream.of(child));
    }

    private static <T> T edt(Callable<T> action) throws Exception {
        var result = new FutureTask<>(action);
        SwingUtilities.invokeLater(result);
        return result.get(5, TimeUnit.SECONDS);
    }

    private static void await(Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(6);
        while (System.nanoTime() < deadline) {
            if (edt(condition)) return;
            Thread.sleep(25);
        }
        fail("La navigation attendue ne s'est pas terminée.");
    }

    private static final class SessionStub implements AuthService {
        volatile UserPrincipal current;
        volatile boolean loggedOut;
        boolean permitted;

        UserPrincipal principal(RoleType role) {
            return new UserPrincipal(1L, "Test", null, "admin.test", role, null,
                    permitted ? List.of(AdministrationService.DASHBOARD) : List.of(), null, LocalDateTime.now());
        }

        @Override public AuthResult authenticate(AuthRequest request) {
            assertFalse(SwingUtilities.isEventDispatchThread());
            current = principal(RoleType.ADMIN);
            return AuthResult.success(current);
        }
        @Override public void logout() { current = null; loggedOut = true; }
        @Override public UserPrincipal getCurrentPrincipal() {
            assertFalse(SwingUtilities.isEventDispatchThread());
            return current;
        }
        @Override public UserProfileDto getCurrentProfile() { throw new UnsupportedOperationException(); }
        @Override public UserProfileDto updateCurrentProfile(UserProfileUpdateRequest request) {
            throw new UnsupportedOperationException();
        }
        @Override public void changePassword(PasswordChangeRequest request) { throw new UnsupportedOperationException(); }
    }
}
