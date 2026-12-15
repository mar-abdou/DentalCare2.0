package ma.dentalPro.ui.modules.authentication.view;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import javax.swing.JCheckBox;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.*;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.ui.modules.authentication.controller.impl.LoginControllerImpl;
import ma.dentalPro.ui.view.palette.fields.CustomTextField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class RememberedLoginTest {
    private final Preferences node = Preferences.userRoot().node("dentalpro-test-" + UUID.randomUUID());
    private final RememberedLogin storage = new RememberedLogin(() -> node);

    @AfterEach
    void removeTestPreferences() throws BackingStoreException {
        node.removeNode();
        Preferences.userRoot().flush();
    }

    @Test
    void readsExistingPreferenceKeysOnlyWhenOptedIn() {
        node.put("lastSuccessfulLogin", "previous.user");
        assertEquals("", storage.read());
        node.putBoolean("rememberMe", true);
        assertEquals("previous.user", storage.read());
    }

    @Test
    void keepsOnlyTheLatestUsernameAndConsentThenErasesBoth() throws BackingStoreException {
        storage.save("first.user");
        storage.save("  second.user  ");
        storage.save(" ");
        assertEquals(Set.of("lastSuccessfulLogin", "rememberMe"), Set.of(node.keys()));
        assertEquals("second.user", node.get("lastSuccessfulLogin", ""));
        assertTrue(node.getBoolean("rememberMe", false));
        assertTrue(storage.forget());
        assertArrayEquals(new String[0], node.keys());
        assertEquals("", storage.read());
    }

    @Test
    void unavailablePreferencesDoNotInterruptSignIn() {
        var denied = new RememberedLogin(() -> { throw new SecurityException(); });
        assertEquals("", denied.read());
        assertDoesNotThrow(() -> denied.save("test.user"));
        assertFalse(denied.forget());
    }

    @Test
    void formPrefillsOnlyAfterSuccessAndForgetsAsSoonAsUnchecked() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Requires a Swing display");
        var auth = new SignInStub();
        var controller = new LoginControllerImpl(auth, null);
        SwingUtilities.invokeAndWait(() -> {
            var first = new LoginUI(controller, storage);
            controller.setView(first);
            first.addNotify();
            assertFalse(component(first, JCheckBox.class).isSelected());
        });
        try {
            submit(controller, "admin.test");
            assertEquals("", storage.read());
            SwingUtilities.invokeAndWait(() -> component(controller.getView(), JCheckBox.class).doClick());
            submit(controller, "unknown.user");
            assertEquals("", storage.read());
            submit(controller, "admin.test");
            assertEquals("admin.test", storage.read());
            assertEquals(2, auth.logouts);
        } finally {
            SwingUtilities.invokeAndWait(() -> controller.getView().dispose());
        }

        SwingUtilities.invokeAndWait(() -> {
            var reopened = new LoginUI(controller, storage);
            try {
                assertEquals("admin.test", component(reopened, CustomTextField.class).getText());
                assertEquals(0, component(reopened, JPasswordField.class).getPassword().length);
                var checkbox = component(reopened, JCheckBox.class);
                assertTrue(checkbox.isSelected());
                checkbox.doClick();
            } finally {
                reopened.dispose();
            }
            var forgotten = new LoginUI(controller, storage);
            try {
                assertEquals("", component(forgotten, CustomTextField.class).getText());
                assertFalse(component(forgotten, JCheckBox.class).isSelected());
                assertEquals(3, auth.attempts);
            } finally {
                forgotten.dispose();
            }
        });
    }

    private static void submit(LoginControllerImpl controller, String login) throws Exception {
        var completed = new java.util.concurrent.CountDownLatch(1);
        SwingUtilities.invokeAndWait(() -> {
            var submit = controller.getView().getRootPane().getDefaultButton();
            submit.addPropertyChangeListener("enabled", event -> {
                if (submit.isEnabled()) SwingUtilities.invokeLater(completed::countDown);
            });
            controller.onLoginRequested(login, "example");
        });
        assertTrue(completed.await(5, java.util.concurrent.TimeUnit.SECONDS));
    }

    private static <T extends Component> T component(Container parent, Class<T> type) {
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child)) return type.cast(child);
            if (child instanceof Container container) {
                T found = component(container, type);
                if (found != null) return found;
            }
        }
        return null;
    }

    /** Supplies controller outcomes without opening a patient workspace or connecting to MySQL. */
    private static final class SignInStub implements AuthService {
        int attempts;
        int logouts;

        @Override public AuthResult authenticate(AuthRequest request) {
            attempts++;
            if (!"admin.test".equals(request.login())) return AuthResult.failure("Accès refusé");
            return AuthResult.success(new UserPrincipal(1L, "Admin", null, "admin.test", RoleType.ADMIN,
                    null, List.of(), null, null));
        }

        @Override public void logout() { logouts++; }
        @Override public UserPrincipal getCurrentPrincipal() { throw new UnsupportedOperationException(); }
        @Override public UserProfileDto getCurrentProfile() { throw new UnsupportedOperationException(); }
        @Override public UserProfileDto updateCurrentProfile(UserProfileUpdateRequest request) {
            throw new UnsupportedOperationException();
        }
        @Override public void changePassword(PasswordChangeRequest request) { throw new UnsupportedOperationException(); }
    }
}
