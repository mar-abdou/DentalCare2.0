package ma.dentalPro.service.security.authentication.impl;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.users.Role;
import ma.dentalPro.dto.security.authentication.AuthRequest;
import ma.dentalPro.dto.security.authentication.AuthResult;
import ma.dentalPro.dto.security.authentication.PasswordChangeRequest;
import ma.dentalPro.dto.security.authentication.UserProfileUpdateRequest;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.repository.mySql.security.RoleRepoImpl;
import ma.dentalPro.repository.mySql.security.UserRepoImpl;
import ma.dentalPro.repository.mySql.security.AccountStatisticsRepoImpl;
import ma.dentalPro.service.security.administration.AdministrationService;
import ma.dentalPro.service.security.authorization.AccessDeniedException;
import ma.dentalPro.service.shared.exception.ServiceException;
import org.h2.tools.RunScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {
    private static final long DOCTOR_ID = 10L;
    private static final String DOCTOR_LOGIN = "test.doctor";
    private static final String EXISTING_PASSWORD = "Legacy!1";
    private static final String NEW_PASSWORD = "Changed!2";
    private static final LocalDateTime PREVIOUS_LOGIN = LocalDateTime.of(2026, 11, 1, 9, 0);

    private final MutableClock clock = new MutableClock();
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder(4);
    private Connection connection;
    private UserRepoImpl users;
    private RoleRepoImpl roles;
    private AuthServiceImpl auth;

    @BeforeEach
    void setUp() throws Exception {
        connection = DriverManager.getConnection("jdbc:h2:mem:;MODE=MySQL");
        try (var input = getClass().getResourceAsStream("/db/authentication-test.sql");
             var script = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            RunScript.execute(connection, script);
        }
        insertUser(1L, "test.admin", EXISTING_PASSWORD);
        insertUser(DOCTOR_ID, DOCTOR_LOGIN, EXISTING_PASSWORD);
        execute("INSERT INTO administrateurs (id_utilisateur) VALUES (1)");
        execute("INSERT INTO staff (id_utilisateur, actif) VALUES (?, TRUE)", DOCTOR_ID);
        execute("INSERT INTO medecins (id_utilisateur) VALUES (?)", DOCTOR_ID);
        execute("INSERT INTO utilisateur_roles VALUES (1, 1), (?, 2), (?, 3)", DOCTOR_ID, DOCTOR_ID);
        users = new UserRepoImpl(connection);
        roles = new RoleRepoImpl(connection);
        auth = new AuthServiceImpl(users, roles, new LoginFormValidatorImpl(), passwords, clock);
    }

    @AfterEach
    void closeDatabase() throws SQLException {
        if (connection != null) connection.close();
    }

    @Test
    void signsInActiveStaffAndAdminAndClearsSessionOnLogout() {
        var doctor = signIn(DOCTOR_LOGIN, EXISTING_PASSWORD);
        assertTrue(doctor.isSuccess());
        assertEquals(RoleType.MEDECIN, doctor.getPrincipal().role());
        assertEquals(PREVIOUS_LOGIN, doctor.getPrincipal().previousLoginAt());
        assertEquals(LocalDateTime.now(clock), users.findById(DOCTOR_ID).getLastLoginDate());
        assertEquals(doctor.getPrincipal(), auth.getCurrentPrincipal());

        auth.logout();
        assertNull(auth.getCurrentPrincipal());
        assertThrows(ServiceException.class, auth::getCurrentProfile);

        var admin = signIn("test.admin", EXISTING_PASSWORD);
        assertTrue(admin.isSuccess());
        assertEquals(RoleType.ADMIN, admin.getPrincipal().role());
    }

    @Test
    void disabledStaffGetsTheSameRejectionAsInvalidCredentials() throws SQLException {
        execute("UPDATE staff SET actif = FALSE WHERE id_utilisateur = ?", DOCTOR_ID);

        var disabled = signIn(DOCTOR_LOGIN, EXISTING_PASSWORD);
        var unknown = signIn("test.unknown", EXISTING_PASSWORD);
        var wrongPassword = signIn(DOCTOR_LOGIN, "Wrong!123");
        assertFalse(disabled.isSuccess());
        assertEquals(unknown.getMessage(), disabled.getMessage());
        assertEquals(wrongPassword.getMessage(), disabled.getMessage());
        assertEquals(PREVIOUS_LOGIN, users.findById(DOCTOR_ID).getLastLoginDate());
        assertNull(auth.getCurrentPrincipal());
    }

    @Test
    void loginProfileAndPasswordWritesPreserveEveryRoleAssignment() {
        assertTrue(signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).isSuccess());
        assertDoctorRoleAssignments();
        var originalHash = users.findById(DOCTOR_ID).getMotDePasse();

        assertEquals("Updated name", auth.updateCurrentProfile(profileUpdate()).nom());
        assertDoctorRoleAssignments();
        assertEquals(originalHash, users.findById(DOCTOR_ID).getMotDePasse());

        auth.changePassword(new PasswordChangeRequest(EXISTING_PASSWORD, NEW_PASSWORD, NEW_PASSWORD));
        assertDoctorRoleAssignments();
        var updated = users.findById(DOCTOR_ID);
        assertEquals("Updated name", updated.getNom());
        assertTrue(passwords.matches(NEW_PASSWORD, updated.getMotDePasse()));
        assertFalse(users.updatePassword(DOCTOR_ID, originalHash, passwords.encode("Stale!123")));

        auth.logout();
        assertFalse(signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).isSuccess());
        assertTrue(signIn(DOCTOR_LOGIN, NEW_PASSWORD).isSuccess());
        assertDoctorRoleAssignments();
    }

    @Test
    void genericAccountUpdateLeavesRoleAssignmentsAlone() {
        var user = users.findById(1L);
        user.setRole(roles.findByType(RoleType.MEDECIN));
        assertTrue(users.update(user));
        assertEquals(List.of(1L), roles.findRolesByUtilisateurId(1L).stream().map(Role::getId).toList());
    }

    @Test
    void existingPasswordCanBeUsedAndReplacedEvenIfItPredatesTheCurrentRules() throws SQLException {
        execute("UPDATE utilisateurs SET mot_de_passe = ? WHERE id_utilisateur = ?",
                passwords.encode("legacy"), DOCTOR_ID);

        assertTrue(signIn(DOCTOR_LOGIN, "legacy").isSuccess());
        auth.changePassword(new PasswordChangeRequest("legacy", NEW_PASSWORD, NEW_PASSWORD));
        auth.logout();
        assertTrue(signIn(DOCTOR_LOGIN, NEW_PASSWORD).isSuccess());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Short!1", "lowercase!1", "UPPERCASE!1", "NoDigits!", "NoSymbol1", "Bad\nInput!1"})
    void invalidNewPasswordsAreRejectedWithoutChangingTheHash(String newPassword) {
        assertTrue(signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).isSuccess());
        var originalHash = users.findById(DOCTOR_ID).getMotDePasse();
        assertThrows(ServiceException.class, () ->
                auth.changePassword(new PasswordChangeRequest(EXISTING_PASSWORD, newPassword, newPassword)));
        assertEquals(originalHash, users.findById(DOCTOR_ID).getMotDePasse());
    }

    @Test
    void newPasswordsAreBoundedByBcryptUtf8Bytes() {
        assertTrue(signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).isSuccess());
        var tooLong = "Aa1!" + "é".repeat(35);
        assertThrows(ServiceException.class, () ->
                auth.changePassword(new PasswordChangeRequest(EXISTING_PASSWORD, tooLong, tooLong)));
        var exactLimit = "Aa1!" + "é".repeat(34);
        auth.changePassword(new PasswordChangeRequest(EXISTING_PASSWORD, exactLimit, exactLimit));
        assertTrue(signIn(DOCTOR_LOGIN, exactLimit).isSuccess());
    }

    @Test
    void serviceExpiresAtThirtyMinutesEvenAfterProfileSave() {
        assertTrue(signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).isSuccess());
        clock.advance(Duration.ofMinutes(29));
        assertEquals("Updated name", auth.updateCurrentProfile(profileUpdate()).nom());
        clock.advance(Duration.ofSeconds(59));
        assertNotNull(auth.getCurrentPrincipal());

        clock.advance(Duration.ofSeconds(1));
        assertNull(auth.getCurrentPrincipal());
        assertThrows(ServiceException.class, auth::getCurrentProfile);
        assertThrows(ServiceException.class, () -> auth.updateCurrentProfile(profileUpdate()));
        assertThrows(ServiceException.class, () ->
                auth.changePassword(new PasswordChangeRequest(EXISTING_PASSWORD, NEW_PASSWORD, NEW_PASSWORD)));
    }

    @Test
    void deactivationRevokesActiveSessionAndBlocksRepositoryWrites() throws SQLException {
        assertTrue(signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).isSuccess());
        var accountBeforeDeactivation = users.findById(DOCTOR_ID);
        execute("UPDATE staff SET actif = FALSE WHERE id_utilisateur = ?", DOCTOR_ID);

        assertThrows(ServiceException.class, auth::getCurrentProfile);
        assertNull(auth.getCurrentPrincipal());
        assertFalse(users.updateLastLogin(DOCTOR_ID, LocalDateTime.now(clock).plusMinutes(1)));
        assertFalse(users.updateProfile(accountBeforeDeactivation));
        assertFalse(users.updatePassword(DOCTOR_ID, accountBeforeDeactivation.getMotDePasse(),
                passwords.encode(NEW_PASSWORD)));

        execute("UPDATE staff SET actif = TRUE WHERE id_utilisateur = ?", DOCTOR_ID);
        assertNull(auth.getCurrentPrincipal());
        assertTrue(signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).isSuccess());
    }

    @Test
    void changingTheEffectiveRoleRequiresAnotherSignIn() {
        assertTrue(signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).isSuccess());
        roles.removeRoleFromUser(DOCTOR_ID, 2L);

        assertNull(auth.getCurrentPrincipal());
        assertThrows(ServiceException.class, auth::getCurrentProfile);
        assertEquals(RoleType.SECRETAIRE, signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).getPrincipal().role());
    }

    @Test
    void changingASecondaryRoleAlsoRevokesTheSession() {
        assertTrue(signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).isSuccess());
        roles.removeRoleFromUser(DOCTOR_ID, 3L);

        assertNull(auth.getCurrentPrincipal());
        assertEquals(RoleType.MEDECIN, signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).getPrincipal().role());
    }

    @Test
    void changingPrivilegesRevokesTheSession() throws SQLException {
        assertTrue(signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).isSuccess());
        execute("UPDATE privileges SET code = ? WHERE id_privilege = 1", "AUTH_SESSION_MANAGE");

        assertNull(auth.getCurrentPrincipal());
        assertEquals(List.of("AUTH_SESSION_MANAGE"),
                signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).getPrincipal().privileges());
    }

    @Test
    void aSessionIsDeniedIfTheRepositoryCannotVerifyIt() throws SQLException {
        assertTrue(signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).isSuccess());
        connection.close();

        assertNull(auth.getCurrentPrincipal());
        assertThrows(ServiceException.class, auth::getCurrentProfile);
    }

    private AdministrationService administration() {
        return new AdministrationService(auth, new AccountStatisticsRepoImpl(connection));
    }

    private void grantDashboard() throws SQLException {
        execute("INSERT INTO privileges VALUES (2, 'ADMIN_DASHBOARD_READ', 'Tableau de bord')");
        execute("INSERT INTO role_privileges VALUES (1, 2)");
    }

    @Test void dashboardCountsDistinctUsersAndAllRoleAssignments() throws Exception {
        grantDashboard();
        var admin = signIn("test.admin", EXISTING_PASSWORD).getPrincipal();
        var service = administration();
        assertEquals(2, service.dashboard(admin).active());
        execute("UPDATE staff SET actif = FALSE WHERE id_utilisateur = ?", DOCTOR_ID);
        var stats = service.dashboard(admin);
        assertEquals(2, stats.total());
        assertEquals(1, stats.disabled());
        assertEquals(1, stats.active());
        assertEquals(3, stats.roles().stream().mapToLong(row -> row.total()).sum());
        assertEquals(2, stats.roles().stream().mapToLong(row -> row.disabled()).sum());
        assertEquals(admin.id(), service.profile(admin).id());
    }

    @Test void missingPrivilegeAndUnauthenticatedUserAreDeniedBeforeReadingCounts() {
        var service = new AdministrationService(auth, () -> fail("Lecture non autorisée"));
        assertThrows(AccessDeniedException.class, () -> service.dashboard(null));
        var admin = signIn("test.admin", EXISTING_PASSWORD).getPrincipal();
        assertThrows(AccessDeniedException.class, () -> service.dashboard(admin));
        assertThrows(AccessDeniedException.class, () -> service.profile(admin));
    }

    @Test void doctorAndSecretaryCannotUseAnAdminIdentityOrIncorrectGrant() throws Exception {
        grantDashboard();
        var admin = signIn("test.admin", EXISTING_PASSWORD).getPrincipal();
        execute("INSERT INTO role_privileges VALUES (2, 2), (3, 2)");
        var service = administration();
        var doctor = signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).getPrincipal();
        assertFalse(doctor.privileges().contains(AdministrationService.DASHBOARD));
        assertThrows(AccessDeniedException.class, () -> service.dashboard(doctor));
        assertThrows(AccessDeniedException.class, () -> service.dashboard(admin));
        roles.removeRoleFromUser(DOCTOR_ID, 2L);
        var secretary = signIn(DOCTOR_LOGIN, EXISTING_PASSWORD).getPrincipal();
        assertEquals(RoleType.SECRETAIRE, secretary.role());
        assertThrows(AccessDeniedException.class, () -> service.dashboard(secretary));
        assertThrows(AccessDeniedException.class, () -> service.profile(admin));
    }

    @Test void logoutExpiryAndPrivilegeRevocationBlockTheDashboard() throws Exception {
        grantDashboard();
        var service = administration();
        var admin = signIn("test.admin", EXISTING_PASSWORD).getPrincipal();
        auth.logout();
        assertThrows(AccessDeniedException.class, () -> service.dashboard(admin));
        clock.advance(Duration.ofSeconds(1));
        var renewed = signIn("test.admin", EXISTING_PASSWORD).getPrincipal();
        assertThrows(AccessDeniedException.class, () -> service.dashboard(admin));
        clock.advance(Duration.ofMinutes(30));
        assertThrows(AccessDeniedException.class, () -> service.dashboard(renewed));
        var current = signIn("test.admin", EXISTING_PASSWORD).getPrincipal();
        execute("UPDATE privileges SET code='OTHER' WHERE id_privilege=2");
        assertThrows(AccessDeniedException.class, () -> service.dashboard(current));
        assertNull(auth.getCurrentPrincipal());
    }

    @Test void legacyClinicalGrantsAreFilteredFromSessionAndProfile() throws Exception {
        grantDashboard();
        execute("INSERT INTO privileges VALUES (3,'PATIENT_READ','Patients'), (4,'MEDICAL_RECORD_READ','Dossier')");
        execute("INSERT INTO role_privileges VALUES (1,3),(1,4),(2,3),(2,4),(3,3),(3,4)");
        var admin = signIn("test.admin", EXISTING_PASSWORD).getPrincipal();
        assertEquals(List.of("ADMIN_DASHBOARD_READ","PROFILE_SELF_MANAGE"), admin.privileges());
        assertFalse(administration().profile(admin).privileges().contains("Dossier"));
        assertTrue(roles.getPrivileges(2L).contains("MEDICAL_RECORD_READ"));
        assertTrue(roles.getPrivileges(3L).contains("PATIENT_READ"));
        assertFalse(roles.getPrivileges(3L).contains("MEDICAL_RECORD_READ"));
    }

    @Test void adminEditsOwnProfileAndPasswordWithoutLosingDashboardOrExtendingSession() throws Exception {
        grantDashboard();
        var admin = signIn("test.admin", EXISTING_PASSWORD).getPrincipal();
        var service = administration();
        clock.advance(Duration.ofMinutes(25));
        var updated = service.saveProfile(admin, profileUpdate());
        assertEquals("Updated name", updated.nom());
        assertEquals("Updated name", service.checkSession(admin).nom());
        service.changePassword(admin, new PasswordChangeRequest(EXISTING_PASSWORD, NEW_PASSWORD, NEW_PASSWORD));
        assertEquals(2, service.dashboard(admin).total());
        clock.advance(Duration.ofMinutes(5));
        assertThrows(AccessDeniedException.class, () -> service.profile(admin));
        assertFalse(signIn("test.admin", EXISTING_PASSWORD).isSuccess());
        assertTrue(signIn("test.admin", NEW_PASSWORD).isSuccess());
    }

    @Test void profileChangesRequireAnIndependentPermission() throws Exception {
        grantDashboard();
        execute("UPDATE privileges SET code='AUTH_SESSION_MANAGE' WHERE id_privilege=1");
        var admin = signIn("test.admin", EXISTING_PASSWORD).getPrincipal();
        var service = administration();
        assertNotNull(service.dashboard(admin));
        assertThrows(AccessDeniedException.class, () -> service.saveProfile(admin, profileUpdate()));
        assertThrows(AccessDeniedException.class, () -> service.changePassword(admin,
                new PasswordChangeRequest(EXISTING_PASSWORD, NEW_PASSWORD, NEW_PASSWORD)));
    }

    private AuthResult signIn(String login, String password) {
        return auth.authenticate(new AuthRequest(login, password));
    }

    private UserProfileUpdateRequest profileUpdate() {
        return new UserProfileUpdateRequest("Updated name", "Test", "doctor@example.test",
                null, null, null, null, null);
    }

    private void assertDoctorRoleAssignments() {
        assertEquals(List.of(2L, 3L), roles.findRolesByUtilisateurId(DOCTOR_ID).stream().map(Role::getId).toList());
    }

    private void insertUser(long id, String login, String password) throws SQLException {
        execute("""
                INSERT INTO utilisateurs (id_utilisateur, nom, login, mot_de_passe, last_login_date)
                VALUES (?, 'Test user', ?, ?, ?)
                """, id, login, passwords.encode(password), PREVIOUS_LOGIN);
    }

    private void execute(String sql, Object... parameters) throws SQLException {
        try (var statement = JdbcUtil.prepareStatement(connection, sql, false, parameters)) {
            statement.executeUpdate();
        }
    }

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-12-08T09:00:00Z");

        void advance(Duration elapsed) {
            now = now.plus(elapsed);
        }

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(now, zone); }
        @Override public Instant instant() { return now; }
    }
}
