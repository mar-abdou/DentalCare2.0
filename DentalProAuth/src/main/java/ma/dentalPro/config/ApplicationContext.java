package ma.dentalPro.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import ma.dentalPro.repository.api.patient.AntecedentRepo;
import ma.dentalPro.repository.api.patient.DossierMedicalRepo;
import ma.dentalPro.repository.api.patient.PatientRepo;
import ma.dentalPro.repository.api.security.RoleRepo;
import ma.dentalPro.repository.api.security.UserRepo;
import ma.dentalPro.service.patient.api.*;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.authentication.api.LoginFormValidator;
import ma.dentalPro.service.security.authentication.api.PasswordEncoder;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.repository.api.agenda.IndisponibiliteRepo;
import ma.dentalPro.repository.api.agenda.RendezVousRepo;
import ma.dentalPro.service.agenda.api.FileAttenteService;
import ma.dentalPro.service.agenda.api.IndisponibiliteService;
import ma.dentalPro.service.agenda.api.RendezVousFormValidator;
import ma.dentalPro.service.agenda.api.RendezVousService;
import ma.dentalPro.ui.modules.agenda.controller.api.AgendaController;

// Factory - Singleton
public class ApplicationContext {

   private static final String CONFIG_PROPERTY = "dentalpro.config";
   private static final String CONFIG_FILE = "application.properties";

   private final static ApplicationContext INSTANCE = new ApplicationContext() ;

    Map<Class<?>, Object> beansByClass = new HashMap<>();
    private Connection connection;
    private String initializationError;

    private ApplicationContext() {

        try {
            Properties props = new Properties();
            try (var configFile = openExternalConfiguration()) {
                props.load(configFile);
            }

            var patientRepoClassName = requiredProperty(props, "dao.patientDao");
            var antecedentRepoClassName = requiredProperty(props, "dao.antecedentDao");
            var dossierMedicalRepoClassName = requiredProperty(props, "dao.dossierMedicalDao");
            var patientServiceClassName = requiredProperty(props, "service.patient");
            var antecedentServiceClassName = requiredProperty(props, "service.antecedent");
            var dossierMedicalServiceClassName = requiredProperty(props, "service.dossierMedical");
            var registrationServiceClassName = requiredProperty(props, "service.patientRegistration");
            var patientFormValidatorClassName = requiredProperty(props, "service.patientFormValidator");
            var patientControllerClassName = requiredProperty(props, "controller.patientController");
            var userRepoClassName = requiredProperty(props, "dao.userDao");
            var roleRepoClassName = requiredProperty(props, "dao.roleDao");
            var validatorClassName = requiredProperty(props, "service.loginFormValidator");
            var passwordEncoderClassName = requiredProperty(props, "service.passwordEncoder");
            var authServiceClassName = requiredProperty(props, "service.authService");
            var loginControllerClassName = requiredProperty(props, "controller.loginController");
            // ===== MODULE AGENDA =====
            var rdvRepoClassName = requiredProperty(props, "dao.rdvDao");
            var indisponibiliteRepoClassName = requiredProperty(props, "dao.indisponibiliteDao");
            var rdvFormValidatorClassName = requiredProperty(props, "service.rdvFormValidator");
            var rdvServiceClassName = requiredProperty(props, "service.rdv");
            var indisponibiliteServiceClassName = requiredProperty(props, "service.indisponibilite");
            var fileAttenteServiceClassName = requiredProperty(props, "service.fileAttente");
            var agendaControllerClassName = requiredProperty(props, "controller.agendaController");

            var cPatientRepo = Class.forName(patientRepoClassName);
            var cAntecedentRepo = Class.forName(antecedentRepoClassName);
            var cDossierMedicalRepo = Class.forName(dossierMedicalRepoClassName);
            var cPatientService = Class.forName(patientServiceClassName);
            var cAntecedentService = Class.forName(antecedentServiceClassName);
            var cDossierMedicalService = Class.forName(dossierMedicalServiceClassName);
            var cRegistrationService = Class.forName(registrationServiceClassName);
            var cPatientFormValidator = Class.forName(patientFormValidatorClassName);
            var cPatientCtr = Class.forName(patientControllerClassName);
            var cUserRepo = Class.forName(userRepoClassName);
            var cRoleRepo = Class.forName(roleRepoClassName);
            var cValidator = Class.forName(validatorClassName);
            var cPasswordEncoder = Class.forName(passwordEncoderClassName);
            var cAuthService = Class.forName(authServiceClassName);
            var cLoginController = Class.forName(loginControllerClassName);
            var cRdvRepo = Class.forName(rdvRepoClassName);
            var cIndisponibiliteRepo = Class.forName(indisponibiliteRepoClassName);
            var cRdvFormValidator = Class.forName(rdvFormValidatorClassName);
            var cRdvService = Class.forName(rdvServiceClassName);
            var cIndisponibiliteService = Class.forName(indisponibiliteServiceClassName);
            var cFileAttenteService = Class.forName(fileAttenteServiceClassName);
            var cAgendaController = Class.forName(agendaControllerClassName);

            connection = JdbcConnectionFactory.createConnection(props);

            PatientRepo repo = (PatientRepo)cPatientRepo
                                        .getDeclaredConstructor(Connection.class)
                                        .newInstance(connection);
            AntecedentRepo antecedentRepo = (AntecedentRepo)cAntecedentRepo
                                        .getDeclaredConstructor(Connection.class)
                                        .newInstance(connection);
            DossierMedicalRepo dossierMedicalRepo =
                                        (DossierMedicalRepo)cDossierMedicalRepo
                                        .getDeclaredConstructor(Connection.class)
                                        .newInstance(connection);
            PatientFormValidator patientFormValidator =
                                        (PatientFormValidator)cPatientFormValidator
                                        .getDeclaredConstructor()
                                        .newInstance();
            var transactionManager = new JdbcTransactionManager(connection);
            AntecedentService antecedentService = (AntecedentService)cAntecedentService
                                        .getDeclaredConstructor(AntecedentRepo.class)
                                        .newInstance(antecedentRepo);
            DossierMedicalService dossierMedicalService =
                                        (DossierMedicalService)cDossierMedicalService
                                        .getDeclaredConstructor(DossierMedicalRepo.class)
                                        .newInstance(dossierMedicalRepo);
            PatientService service = (PatientService)cPatientService
                                        .getDeclaredConstructor(
                                                PatientRepo.class,
                                                AntecedentService.class,
                                                PatientFormValidator.class,
                                                JdbcTransactionManager.class)
                                        .newInstance(
                                                repo, antecedentService,
                                                patientFormValidator, transactionManager);
            PatientRegistrationService registrationService =
                                        (PatientRegistrationService)cRegistrationService
                                        .getDeclaredConstructor(
                                                PatientRepo.class,
                                                AntecedentService.class,
                                                DossierMedicalService.class,
                                                PatientFormValidator.class,
                                                JdbcTransactionManager.class)
                                        .newInstance(
                                                repo, antecedentService, dossierMedicalService,
                                                patientFormValidator, transactionManager);
            PatientController controller = (PatientController)cPatientCtr
                                        .getDeclaredConstructor(
                                                PatientService.class,
                                                PatientRegistrationService.class,
                                                AntecedentService.class,
                                                DossierMedicalService.class)
                                        .newInstance(
                                                service, registrationService,
                                                antecedentService, dossierMedicalService);
            UserRepo userRepo = (UserRepo)cUserRepo
                                        .getDeclaredConstructor(Connection.class)
                                        .newInstance(connection);
            RoleRepo roleRepo = (RoleRepo)cRoleRepo
                                        .getDeclaredConstructor(Connection.class)
                                        .newInstance(connection);
            LoginFormValidator validator = (LoginFormValidator)cValidator
                                        .getDeclaredConstructor()
                                        .newInstance();
            PasswordEncoder passwordEncoder = (PasswordEncoder)cPasswordEncoder
                                        .getDeclaredConstructor()
                                        .newInstance();
            AuthService authService = (AuthService)cAuthService
                                        .getDeclaredConstructor(
                                                UserRepo.class,
                                                RoleRepo.class,
                                                LoginFormValidator.class,
                                                PasswordEncoder.class)
                                        .newInstance(userRepo, roleRepo, validator, passwordEncoder);
            LoginController loginController = (LoginController)cLoginController
                                        .getDeclaredConstructor(
                                                AuthService.class,
                                                PatientController.class)
                                        .newInstance(authService, controller);
            // ===================== MODULE AGENDA =====================
            RendezVousRepo rdvRepo = (RendezVousRepo)cRdvRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            IndisponibiliteRepo indisponibiliteRepo = (IndisponibiliteRepo)cIndisponibiliteRepo
                    .getDeclaredConstructor(Connection.class)
                    .newInstance(connection);
            RendezVousFormValidator rdvFormValidator = (RendezVousFormValidator)cRdvFormValidator
                    .getDeclaredConstructor()
                    .newInstance();
            RendezVousService rdvService = (RendezVousService)cRdvService
                    .getDeclaredConstructor(
                            RendezVousRepo.class,
                            IndisponibiliteRepo.class,
                            DossierMedicalRepo.class,
                            RendezVousFormValidator.class,
                            JdbcTransactionManager.class)
                    .newInstance(
                            rdvRepo, indisponibiliteRepo, dossierMedicalRepo,
                            rdvFormValidator, transactionManager);
            IndisponibiliteService indisponibiliteService =
                    (IndisponibiliteService)cIndisponibiliteService
                            .getDeclaredConstructor(
                                    IndisponibiliteRepo.class,
                                    RendezVousRepo.class,
                                    RendezVousFormValidator.class,
                                    JdbcTransactionManager.class)
                            .newInstance(
                                    indisponibiliteRepo, rdvRepo,
                                    rdvFormValidator, transactionManager);
            FileAttenteService fileAttenteService = (FileAttenteService)cFileAttenteService
                    .getDeclaredConstructor(
                            RendezVousRepo.class,
                            RendezVousService.class)
                    .newInstance(rdvRepo, rdvService);
            AgendaController agendaController = (AgendaController)cAgendaController
                    .getDeclaredConstructor(
                            RendezVousService.class,
                            IndisponibiliteService.class,
                            FileAttenteService.class)
                    .newInstance(rdvService, indisponibiliteService, fileAttenteService);
            beansByClass.put(RendezVousRepo.class, rdvRepo);
            beansByClass.put(IndisponibiliteRepo.class, indisponibiliteRepo);
            beansByClass.put(RendezVousFormValidator.class, rdvFormValidator);
            beansByClass.put(RendezVousService.class, rdvService);
            beansByClass.put(IndisponibiliteService.class, indisponibiliteService);
            beansByClass.put(FileAttenteService.class, fileAttenteService);
            beansByClass.put(AgendaController.class, agendaController);
            beansByClass.put(Connection.class, connection);
            beansByClass.put(PatientRepo.class, repo);
            beansByClass.put(AntecedentRepo.class, antecedentRepo);
            beansByClass.put(DossierMedicalRepo.class, dossierMedicalRepo);
            beansByClass.put(PatientService.class, service);
            beansByClass.put(AntecedentService.class, antecedentService);
            beansByClass.put(DossierMedicalService.class, dossierMedicalService);
            beansByClass.put(PatientRegistrationService.class, registrationService);
            beansByClass.put(JdbcTransactionManager.class, transactionManager);
            beansByClass.put(PatientFormValidator.class, patientFormValidator);
            beansByClass.put(PatientController.class, controller);
            beansByClass.put(UserRepo.class, userRepo);
            beansByClass.put(RoleRepo.class, roleRepo);
            beansByClass.put(LoginFormValidator.class, validator);
            beansByClass.put(PasswordEncoder.class, passwordEncoder);
            beansByClass.put(AuthService.class, authService);
            beansByClass.put(LoginController.class, loginController);


            /**
             * On peut demande à la JVM d’exécuter closeConnection() juste avant l’arrêt de l’application :
             * @Runtime.getRuntime() récupère l’environnement d’exécution de la JVM.
             * @addShutdownHook(...) enregistre une tâche à exécuter lors de l’arrêt.
             * @newThread(...) crée cette tâche.
             * @this::closeConnection est une référence vers la méthode closeConnection().
              */
            Runtime.getRuntime().addShutdownHook(new Thread(this::closeConnection));


        }
        catch (IOException e) {
            failInitialization("Lecture de application.properties impossible.\n\n" + e.getMessage(), e);
        }
        catch (ClassNotFoundException e) {
            failInitialization("Une classe déclarée dans application.properties est introuvable :\n"
                    + e.getMessage(), e);
        }
        catch (NoSuchMethodException e) {
            failInitialization("Un composant configuré ne possède pas le constructeur attendu :\n"
                    + e.getMessage(), e);
        }
        catch (InstantiationException e) {
            failInitialization("Impossible de créer un composant de l’application :\n"
                    + e.getMessage(), e);
        }
        catch (IllegalStateException e) {
            failInitialization(e.getMessage(), e);
        }
        catch (Exception e) {
            var cause = rootCause(e);
            var message = cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
            failInitialization(message, cause);
        }

    }

    public static ApplicationContext getInstance() {
       return INSTANCE;
    }

    public <T> T getBean(Class<T> beanClass) {
                        var objet =  beansByClass.get(beanClass);
                        return beanClass.cast(objet);
    }

    public boolean isReady() {
        return initializationError == null && connection != null
                && beansByClass.containsKey(LoginController.class);
    }

    public String getInitializationError() {
        return initializationError;
    }

    private String requiredProperty(Properties properties, String key) {
        var value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Propriété obligatoire absente ou vide dans application.properties : " + key);
        }
        return value.trim();
    }

    private void failInitialization(String message, Throwable error) {
        initializationError = message;
        System.err.println("Échec du démarrage de DentalPro : " + message);
        if (error != null) error.printStackTrace(System.err);
        closeConnection();
        beansByClass.clear();
    }

    private Throwable rootCause(Throwable error) {
        var cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
    }

    /**
     * Recherche une configuration externe. L'option JVM est prioritaire, puis
     * viennent le répertoire courant, le répertoire du JAR et le chemin utilisé
     * pendant le développement dans l'IDE.
     */
    private InputStream openExternalConfiguration() throws IOException {
        var configuredPath = System.getProperty(CONFIG_PROPERTY);
        if (configuredPath != null && !configuredPath.isBlank()) {
            return openRequired(Path.of(configuredPath),
                    "Le fichier indiqué par -D" + CONFIG_PROPERTY + " est introuvable");
        }

        var workingDirectoryFile = Path.of(CONFIG_FILE).toAbsolutePath().normalize();
        if (Files.isRegularFile(workingDirectoryFile)) {
            return Files.newInputStream(workingDirectoryFile);
        }

        try {
            var applicationLocation = Path.of(ApplicationContext.class
                    .getProtectionDomain().getCodeSource().getLocation().toURI());
            var applicationDirectory = Files.isDirectory(applicationLocation)
                    ? applicationLocation
                    : applicationLocation.getParent();
            if (applicationDirectory != null) {
                var jarDirectoryFile = applicationDirectory.resolve(CONFIG_FILE).normalize();
                if (Files.isRegularFile(jarDirectoryFile)) {
                    return Files.newInputStream(jarDirectoryFile);
                }
            }
        } catch (Exception ignored) {
            // La recherche continue avec le chemin de développement.
        }

        var developmentFile = Path.of("src", "main", "resources", CONFIG_FILE)
                .toAbsolutePath().normalize();
        if (Files.isRegularFile(developmentFile)) {
            return Files.newInputStream(developmentFile);
        }

        throw new IOException("Fichier " + CONFIG_FILE + " introuvable. "
                + "Placez-le à côté du JAR ou indiquez son chemin avec -D"
                + CONFIG_PROPERTY + "=/chemin/application.properties");
    }

    private InputStream openRequired(Path path, String message) throws IOException {
        var normalizedPath = path.toAbsolutePath().normalize();
        if (!Files.isRegularFile(normalizedPath)) {
            throw new IOException(message + " : " + normalizedPath);
        }
        return Files.newInputStream(normalizedPath);
    }

    private void closeConnection() {
        if (connection == null) {
            return;
        }
        try {
            if (!connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            System.err.println("Error while closing JDBC connection : " + e.getMessage());
        }
    }

}
