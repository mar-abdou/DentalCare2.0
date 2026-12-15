package ma.dentalPro.service.security.authentication.impl;

import java.io.InputStreamReader;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.Stream;
import javax.swing.*;
import ma.dentalPro.ui.modules.authentication.controller.impl.LoginControllerImpl;
import ma.dentalPro.ui.modules.authentication.view.PasswordRecoveryDialog;
import ma.dentalPro.ui.view.palette.fields.CustomTextField;
import ma.dentalPro.dto.security.authentication.AuthRequest;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.repository.mySql.security.PasswordRecoveryRepository;
import ma.dentalPro.repository.mySql.security.RoleRepoImpl;
import ma.dentalPro.repository.mySql.security.UserRepoImpl;
import ma.dentalPro.service.shared.exception.ServiceException;
import org.h2.tools.RunScript;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class PasswordRecoveryTest {
    private static final String EMAIL = "doctor@example.test";
    private static final String OLD = "Old!Pass123";
    private static final String NEW = "New!Pass234";
    private final String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL";
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final List<String> inbox = new CopyOnWriteArrayList<>();
    private Connection database;
    private PasswordRecoveryRepository repository;
    private PasswordRecoveryService service;
    private AuthServiceImpl auth;

    @BeforeEach void setUp() throws Exception {
        database = connect();
        script("/db/authentication-test.sql");
        script("/db/migration_password_recovery.sql");
        execute("INSERT INTO utilisateurs (id_utilisateur, login, nom, email, mot_de_passe) VALUES (1,'doctor','Test',?,?)",
                EMAIL, encoder.encode(OLD));
        execute("INSERT INTO staff (id_utilisateur, actif) VALUES (1, TRUE)");
        execute("INSERT INTO medecins (id_utilisateur) VALUES (1)");
        execute("INSERT INTO utilisateur_roles VALUES (1, 2)");
        repository = new PasswordRecoveryRepository(this::connect);
        service = newService();
        auth = new AuthServiceImpl(new UserRepoImpl(database), new RoleRepoImpl(database),
                new LoginFormValidatorImpl(), encoder);
    }

    private PasswordRecoveryService newService() {
        return new PasswordRecoveryService(repository, encoder, (to, code) -> {
            assertEquals(EMAIL, to);
            inbox.add(code);
        }, Runnable::run);
    }

    @AfterEach void close() throws Exception { database.close(); }

    @Test void throttlesAcrossClientsAndStoresOnlyHashes() throws Exception {
        service.request("  " + EMAIL + " ");
        newService().request(EMAIL);
        assertEquals(1, inbox.size());
        String hash = scalar("SELECT code_hash FROM password_recovery");
        assertTrue(encoder.matches(inbox.getFirst(), hash));
        long remaining = Long.parseLong(scalar("SELECT expires_at - UNIX_TIMESTAMP() FROM password_recovery"));
        assertTrue(remaining > 590 && remaining <= 600);
        String grant = service.verify(EMAIL, inbox.getFirst());
        assertNull(scalar("SELECT code_hash FROM password_recovery"));
        assertEquals("32", scalar("SELECT OCTET_LENGTH(grant_hash) FROM password_recovery"));
        assertThrows(ServiceException.class, () -> service.reset(EMAIL, grant + "x", NEW, NEW));
    }

    @Test void sendsNothingForDisabledAndUnknownAccountsAndUsesSameVerificationError() throws Exception {
        execute("UPDATE staff SET actif=FALSE");
        service.request(EMAIL);
        service.request("unknown@example.test");
        assertTrue(inbox.isEmpty());
        assertEquals("0", scalar("SELECT COUNT(*) FROM password_recovery"));
        var disabled = assertThrows(ServiceException.class, () -> service.verify(EMAIL, "incorrect"));
        var unknown = assertThrows(ServiceException.class, () -> service.verify("unknown@example.test", "incorrect"));
        assertEquals(unknown.getMessage(), disabled.getMessage());
        assertThrows(ServiceException.class, () -> service.request("invalid"));
    }

    @Test void fiveWrongCodesLockTheChallengeEvenAfterRestart() throws Exception {
        service.request(EMAIL);
        for (int i = 0; i < 5; i++) {
            assertThrows(ServiceException.class, () -> service.verify(EMAIL, "incorrect"));
        }
        var restarted = newService();
        restarted.request(EMAIL);
        assertEquals(1, inbox.size());
        assertEquals("0", scalar("SELECT attempts_left FROM password_recovery"));
        assertThrows(ServiceException.class, () -> restarted.verify(EMAIL, inbox.getFirst()));
    }

    @Test void expiryRejectsCodeAndGrantAndPermitsNewRequest() throws Exception {
        service.request(EMAIL);
        expire();
        assertThrows(ServiceException.class, () -> service.verify(EMAIL, inbox.getFirst()));
        service.request(EMAIL);
        assertEquals(2, inbox.size());
        assertThrows(ServiceException.class, () -> service.verify(EMAIL, inbox.getFirst()));
        String grant = service.verify(EMAIL, inbox.getLast());
        expire();
        assertThrows(ServiceException.class, () -> service.reset(EMAIL, grant, NEW, NEW));
    }

    @Test void verifiedResetEnforcesPolicyConsumesGrantAndRevokesOldSession() throws Exception {
        assertTrue(signIn(OLD));
        service.request(EMAIL);
        String grant = newService().verify(EMAIL, inbox.getFirst());
        assertThrows(ServiceException.class, () -> service.verify(EMAIL, inbox.getFirst()));
        assertThrows(ServiceException.class, () -> service.reset(EMAIL, grant, "weak", "weak"));
        assertThrows(ServiceException.class, () -> service.reset(EMAIL, grant, NEW, OLD));
        assertThrows(ServiceException.class, () -> service.reset(EMAIL, grant, OLD, OLD));
        assertNotNull(auth.getCurrentPrincipal());
        service.reset(EMAIL, grant, NEW, NEW);
        assertNull(auth.getCurrentPrincipal());
        assertThrows(ServiceException.class, () -> auth.getCurrentProfile());
        assertThrows(ServiceException.class, () -> service.reset(EMAIL, grant, NEW, NEW));
        assertNull(scalar("SELECT grant_hash FROM password_recovery"));
        assertFalse(signIn(OLD));
        assertTrue(signIn(NEW));
        assertEquals("2", scalar("SELECT id_role FROM utilisateur_roles WHERE id_utilisateur=1"));
    }

    @Test void deactivationAfterRequestOrVerificationBlocksRecovery() throws Exception {
        service.request(EMAIL);
        execute("UPDATE staff SET actif=FALSE");
        assertThrows(ServiceException.class, () -> service.verify(EMAIL, inbox.getFirst()));
        execute("UPDATE staff SET actif=TRUE");
        String grant = service.verify(EMAIL, inbox.getFirst());
        execute("UPDATE staff SET actif=FALSE");
        assertThrows(ServiceException.class, () -> service.reset(EMAIL, grant, NEW, NEW));
        assertFalse(signIn(OLD));
        assertTrue(encoder.matches(OLD, scalar("SELECT mot_de_passe FROM utilisateurs")));
    }

    @Test void changingEmailOrPasswordInvalidatesTheIssuedSecret() throws Exception {
        service.request(EMAIL);
        execute("UPDATE utilisateurs SET email='other@example.test'");
        assertThrows(ServiceException.class, () -> service.verify("other@example.test", inbox.getFirst()));
        assertThrows(ServiceException.class, () -> service.verify(EMAIL, inbox.getFirst()));
        execute("UPDATE utilisateurs SET email=?,mot_de_passe=?", EMAIL, encoder.encode(NEW));
        assertThrows(ServiceException.class, () -> service.verify(EMAIL, inbox.getFirst()));
    }

    @Test void concurrentVerificationGivesExactlyOneClientAResetGrant() throws Exception {
        service.request(EMAIL);
        var start = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<Boolean> verify = () -> {
                start.await();
                try {
                    service.verify(EMAIL, inbox.getFirst());
                    return true;
                } catch (ServiceException denied) {
                    return false;
                }
            };
            var first = workers.submit(verify);
            var second = workers.submit(verify);
            start.countDown();
            assertNotEquals(first.get(), second.get());
        }
    }

    @Test void missingMailConfigurationAndDeliveryFailureDoNotDiscloseAccountStatus() {
        var unavailable = new PasswordRecoveryService(repository, encoder, null, Runnable::run);
        var known = assertThrows(ServiceException.class, () -> unavailable.request(EMAIL));
        var unknown = assertThrows(ServiceException.class, () -> unavailable.request("unknown@example.test"));
        assertEquals(known.getMessage(), unknown.getMessage());
        var broken = new PasswordRecoveryService(repository, encoder,
                (to, code) -> { throw new java.io.IOException("test"); }, Runnable::run);
        assertDoesNotThrow(() -> broken.request(EMAIL));
        assertDoesNotThrow(() -> broken.request("unknown@example.test"));
        assertTrue(inbox.isEmpty());
    }

    @Test void swingLinkOpensTheRecoveryFlowAndReturnsToLogin() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless());
        var login = new LoginControllerImpl(auth, null);
        login.setRecoveryService(service);
        edt(() -> { login.showLoginView(); return null; });
        var frame = login.getView();
        try {
            var link = edt(() -> descendants(frame).filter(JButton.class::isInstance).map(JButton.class::cast)
                    .filter(button -> "Mot de passe oublié ?".equals(button.getText())).findFirst().orElseThrow());
            SwingUtilities.invokeLater(link::doClick);
            var dialog = await(() -> Stream.of(frame.getOwnedWindows()).filter(Window::isShowing)
                    .filter(PasswordRecoveryDialog.class::isInstance).map(PasswordRecoveryDialog.class::cast)
                    .findFirst().orElse(null), value -> value != null);
            edt(() -> {
                descendants(dialog).filter(CustomTextField.class::isInstance).map(CustomTextField.class::cast)
                        .filter(Component::isShowing).findFirst().orElseThrow().setText(EMAIL);
                dialog.getRootPane().getDefaultButton().doClick();
                return null;
            });
            await(dialog::step, step -> step == PasswordRecoveryDialog.Step.CODE);
            edt(() -> {
                passwordFields(dialog).getFirst().setText(inbox.getFirst());
                dialog.getRootPane().getDefaultButton().doClick();
                return null;
            });
            await(dialog::step, step -> step == PasswordRecoveryDialog.Step.PASSWORD);
            edt(() -> {
                var fields = passwordFields(dialog);
                fields.get(0).setText(NEW);
                fields.get(1).setText(NEW);
                dialog.getRootPane().getDefaultButton().doClick();
                return null;
            });
            await(dialog::isDisplayable, shown -> !shown);
            var success = await(() -> Stream.of(Window.getWindows()).filter(Window::isShowing)
                    .filter(window -> descendants(window).anyMatch(c -> c instanceof JTextArea area
                            && area.getText().startsWith("Mot de passe réinitialisé."))).findFirst().orElse(null),
                    window -> window != null);
            edt(() -> { success.dispose(); assertTrue(frame.isShowing()); return null; });
            assertTrue(signIn(NEW));
        } finally {
            edt(() -> { frame.dispose(); return null; });
        }
    }

    private static List<JPasswordField> passwordFields(Container dialog) {
        return descendants(dialog).filter(JPasswordField.class::isInstance).map(JPasswordField.class::cast)
                .filter(Component::isShowing).toList();
    }

    private static Stream<Component> descendants(Container parent) {
        return Stream.of(parent.getComponents()).flatMap(child -> child instanceof Container nested
                ? Stream.concat(Stream.of(child), descendants(nested)) : Stream.of(child));
    }

    private static <T> T edt(Callable<T> action) throws Exception {
        var result = new FutureTask<>(action);
        SwingUtilities.invokeLater(result);
        return result.get(5, TimeUnit.SECONDS);
    }

    private static <T> T await(Callable<T> read, Predicate<T> ready) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        while (System.nanoTime() < deadline) {
            T value = edt(read);
            if (ready.test(value)) return value;
            Thread.sleep(25);
        }
        throw new AssertionError("Le dialogue de récupération n'a pas atteint l'étape attendue.");
    }

    private void expire() throws SQLException {
        execute("UPDATE password_recovery SET expires_at=UNIX_TIMESTAMP()");
    }

    private boolean signIn(String password) {
        return auth.authenticate(new AuthRequest("doctor", password)).isSuccess();
    }

    private String scalar(String sql) throws SQLException {
        try (var statement = database.createStatement(); var row = statement.executeQuery(sql)) {
            assertTrue(row.next());
            return row.getString(1);
        }
    }

    private void execute(String sql, Object... args) throws SQLException {
        try (var statement = JdbcUtil.prepareStatement(database, sql, false, args)) {
            statement.executeUpdate();
        }
    }

    private Connection connect() {
        try {
            return DriverManager.getConnection(url);
        } catch (SQLException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private void script(String resource) throws Exception {
        try (var reader = new InputStreamReader(getClass().getResourceAsStream(resource), StandardCharsets.UTF_8)) {
            RunScript.execute(database, reader);
        }
    }
}
