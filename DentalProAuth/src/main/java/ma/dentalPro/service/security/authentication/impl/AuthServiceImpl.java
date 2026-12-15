package ma.dentalPro.service.security.authentication.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.users.*;
import ma.dentalPro.dto.security.authentication.*;
import ma.dentalPro.repository.api.security.RoleRepo;
import ma.dentalPro.repository.api.security.UserRepo;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.authentication.api.LoginFormValidator;
import ma.dentalPro.service.security.authentication.api.PasswordEncoder;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.shared.RepositoryException;
import ma.dentalPro.shared.consoleLog.ConsoleLogger;

public class AuthServiceImpl implements AuthService {

    private static final String INVALID_CREDENTIALS = "Login ou mot de passe incorrect";

    private final UserRepo userDao;
    private final RoleRepo roleDao;
    private final LoginFormValidator validator;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private Session currentSession;

    public AuthServiceImpl(UserRepo userDao, RoleRepo roleDao, LoginFormValidator validator,
                           PasswordEncoder passwordEncoder) {
        this(userDao, roleDao, validator, passwordEncoder, Clock.systemDefaultZone());
    }

    AuthServiceImpl(UserRepo userDao, RoleRepo roleDao, LoginFormValidator validator,
                    PasswordEncoder passwordEncoder, Clock clock) {
        this.userDao = userDao;
        this.roleDao = roleDao;
        this.validator = validator;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    private record RoleAssignment(Long id, RoleType type, List<String> privileges) {}

    private record Session(UserPrincipal principal, Instant expiresAt, List<RoleAssignment> roles, String passwordHash) {}

    /**
     * Exécute le processus complet d'authentification et construit une session
     * sans exposer le mot de passe de l'utilisateur.
     *
     * @param request login et mot de passe saisis
     * @return succès avec un {@link UserPrincipal}, ou échec avec ses messages
     */
    @Override
    public synchronized AuthResult authenticate(AuthRequest request) {
        currentSession = null;
        ConsoleLogger.info("Call for Authentification Service ...");

        // Étape 1 : valider le format des données avant tout accès à la base.
        Map<String, String> errors = validator.validate(request);

        if (!errors.isEmpty()) {

            ConsoleLogger.warn("Form Validation Failed");
            ConsoleLogger.error("Form contains Errors : " + errors.values().toString());
            return AuthResult.failure("Formulaire invalide", errors);
        }

        // Étape 2 : normaliser le login puis rechercher le compte correspondant.
        var normalizedLogin = request.login().trim();
        Utilisateur user = userDao.findByLogin(normalizedLogin);
        if (user == null) {
            ConsoleLogger.warn("Authentification refusée : identifiants incorrects");
            return AuthResult.failure(INVALID_CREDENTIALS);
        }

        // Étape 3 : comparer le mot de passe saisi avec le hash BCrypt stocké.
        boolean passwordMatches = passwordEncoder.matches(
                request.password(),
                user.getMotDePasse()
        );
        if (!passwordMatches || !userDao.isActive(user.getId())) {
            ConsoleLogger.warn("Authentification refusée : identifiants incorrects");
            return AuthResult.failure(INVALID_CREDENTIALS);
        }

        // Le premier rôle reste le rôle effectif de l'application.
        var roles = loadRoleAssignments(user.getId());
        if (roles.isEmpty() || roles.getFirst().type() == null) {
            ConsoleLogger.error("Authentification refusée : aucun rôle valide pour l'utilisateur");
            return AuthResult.failure("Compte sans rôle actif. Contactez un administrateur.");
        }
        var role = roles.getFirst();

        var startedAt = clock.instant();
        var sessionStartedAt = LocalDateTime.ofInstant(startedAt, clock.getZone());
        if (!userDao.updateLastLogin(user.getId(), sessionStartedAt)) {
            return AuthResult.failure(INVALID_CREDENTIALS);
        }

        UserPrincipal principal = new UserPrincipal(
                user.getId(),
                user.getNom(),
                user.getEmail(),
                user.getLogin(),
                role.type(),
                user.getSexe(),
                role.privileges(),
                user.getLastLoginDate(),
                sessionStartedAt
        );

        ConsoleLogger.info("Authentification réussie ^_^");
        currentSession = new Session(principal, startedAt.plus(SESSION_TIMEOUT), roles, user.getMotDePasse());
        return AuthResult.success(principal);
    }

    @Override public synchronized void logout() {
        currentSession = null;
        ConsoleLogger.info("Session utilisateur terminée");
    }

    @Override public synchronized UserPrincipal getCurrentPrincipal() {
        var session = currentSession;
        if (session == null) return null;
        if (hasExpired(session)) {
            currentSession = null;
            return null;
        }

        var userId = session.principal().id();
        try {
            if (userDao.isActiveWithPasswordHash(userId, session.passwordHash())
                    && session.roles().equals(loadRoleAssignments(userId))
                    && !hasExpired(session)) {
                return session.principal();
            }
        } catch (RepositoryException e) {
            ConsoleLogger.warn("Impossible de vérifier la session utilisateur");
        }
        currentSession = null;
        return null;
    }

    private boolean hasExpired(Session session) {
        return !clock.instant().isBefore(session.expiresAt());
    }

    private List<RoleAssignment> loadRoleAssignments(Long userId) {
        return roleDao.findRolesByUtilisateurId(userId).stream()
                .map(role -> new RoleAssignment(role.getId(), role.getType(),
                        List.copyOf(role.getPrivileges() == null
                                ? roleDao.getPrivileges(role.getId()) : role.getPrivileges())))
                .toList();
    }

    @Override public synchronized UserProfileDto getCurrentProfile() {
        var user = requireCurrentUser();
        return toProfile(user);
    }

    @Override public synchronized UserProfileDto updateCurrentProfile(UserProfileUpdateRequest request) {
        if (request == null || request.nom() == null || request.nom().isBlank()) {
            throw new ServiceException("Le nom est obligatoire");
        }
        if (request.email() != null && !request.email().isBlank()
                && !request.email().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ServiceException("Adresse email invalide");
        }
        var user = requireCurrentUser();
        user.setNom(request.nom().trim()); user.setPrenom(clean(request.prenom()));
        user.setEmail(clean(request.email())); user.setAdresse(clean(request.adresse()));
        user.setCin(clean(request.cin())); user.setTel(clean(request.telephone()));
        user.setSexe(request.sexe()); user.setDateNaissance(request.dateNaissance());
        if (!userDao.updateProfile(user)) throw new ServiceException("Le profil n'a pas été modifié");
        var session = currentSession;
        var principal = session.principal();
        var updatedPrincipal = new UserPrincipal(user.getId(), user.getNom(), user.getEmail(),
                user.getLogin(), principal.role(), user.getSexe(), principal.privileges(),
                principal.previousLoginAt(), principal.sessionStartedAt());
        currentSession = new Session(updatedPrincipal, session.expiresAt(), session.roles(), session.passwordHash());
        return toProfile(user);
    }

    @Override public synchronized void changePassword(PasswordChangeRequest request) {
        if (request == null) throw new ServiceException("Les mots de passe sont obligatoires");
        var user = requireCurrentUser();
        if (!passwordEncoder.matches(request.oldPassword(), user.getMotDePasse())) {
            throw new ServiceException("L'ancien mot de passe est incorrect");
        }
        var validationError = PasswordPolicy.validateNewPassword(user.getLogin(), request.newPassword());
        if (validationError != null) throw new ServiceException(validationError);
        if (!request.newPassword().equals(request.newPasswordConfirmation())) {
            throw new ServiceException("La confirmation du nouveau mot de passe est différente");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getMotDePasse())) {
            throw new ServiceException("Le nouveau mot de passe doit être différent de l'ancien");
        }
        var newHash = passwordEncoder.encode(request.newPassword());
        if (!userDao.updatePassword(user.getId(), user.getMotDePasse(), newHash)) {
            throw new ServiceException("Le mot de passe n'a pas été modifié");
        }
        var session = currentSession;
        currentSession = new Session(session.principal(), session.expiresAt(), session.roles(), newHash);
    }

    private Utilisateur requireCurrentUser() {
        var principal = getCurrentPrincipal();
        if (principal == null) throw new ServiceException("Aucune session utilisateur active");
        var user = userDao.findById(principal.id());
        if (user == null) {
            currentSession = null;
            throw new ServiceException("Utilisateur connecté introuvable");
        }
        return user;
    }

    private UserProfileDto toProfile(Utilisateur user) {
        var details = professionalDetails(user);
        var principal = currentSession.principal();
        var privilegeLabels = List.copyOf(roleDao.getPrivilegeLabels(currentSession.roles().getFirst().id()));
        return new UserProfileDto(user.getId(), user.getNom(), user.getPrenom(), user.getEmail(),
                user.getAdresse(), user.getCin(), user.getTel(), user.getSexe(), user.getLogin(),
                user.getDateNaissance(), user.getAvatar(),
                principal.role(),
                principal.previousLoginAt(),
                principal.sessionStartedAt(),
                privilegeLabels,
                java.util.Collections.unmodifiableMap(new LinkedHashMap<>(details)));
    }

    private Map<String, String> professionalDetails(Utilisateur user) {
        var details = new LinkedHashMap<String, String>();
        if (user instanceof Staff staff) {
            put(details, "Matricule", staff.getMatricule());
            put(details, "Fonction", staff.getFonction());
            put(details, "Date de recrutement", staff.getDateRecrutement());
            put(details, "Solde de congé", staff.getSoldeConge());
            put(details, "Salaire", staff.getSalaire() == null ? null : staff.getSalaire() + " DH");
            put(details, "Prime", staff.getPrime() == null ? null : staff.getPrime() + " DH");
            put(details, "Compte staff actif", staff.getActif());
        }
        if (user instanceof Medecin medecin) {
            put(details, "Spécialité", medecin.getSpecialite());
            put(details, "Numéro d'ordre", medecin.getNumeroOrdre());
            put(details, "Grade", medecin.getGrade());
        } else if (user instanceof Secretaire secretaire) {
            put(details, "Poste", secretaire.getPoste());
            put(details, "Niveau d'étude", secretaire.getNiveauEtude());
            put(details, "Langues", secretaire.getLangues());
        } else if (user instanceof Admin admin) {
            put(details, "Niveau d'accès", admin.getNiveauAcces());
            put(details, "Périmètre d'administration", admin.getPerimetreAdministration());
            put(details, "Date de nomination", admin.getDateNomination());
        }
        return details;
    }

    private void put(Map<String, String> target, String label, Object value) {
        target.put(label, value == null ? "Non renseigné" : value.toString());
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

}
