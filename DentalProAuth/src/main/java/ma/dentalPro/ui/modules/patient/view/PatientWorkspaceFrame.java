package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import javax.swing.*;

import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.dto.patient.request.PatientSortField;
import ma.dentalPro.dto.patient.request.SortDirection;
import ma.dentalPro.dto.patient.request.PatientGroupField;

import ma.dentalPro.service.security.authentication.api.AuthService;

import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.authentication.view.CurrentUserProfilePanel;
import ma.dentalPro.ui.modules.agenda.controller.api.AgendaController;
import ma.dentalPro.ui.modules.agenda.view.AgendaPage;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;

import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.layout.AppFooter;
import ma.dentalPro.ui.view.palette.layout.AppHeader;
import ma.dentalPro.ui.view.palette.layout.AppSidebar;
import ma.dentalPro.ui.view.palette.layout.ContextSidebar;

public class PatientWorkspaceFrame extends JFrame
        implements PatientsView.Actions {

    private static final String PATIENTS = "PATIENTS";

    private final PatientController controller;
    private final UserPrincipal principal;
    private final AuthService authService;

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);

    private final ContextSidebar contextSidebar =
            new ContextSidebar();

    private final PatientsView patientsView;
    private final AppSidebar sidebar;

    private final javax.swing.Timer sessionTimer;
    private AgendaPage agendaPage;

    // Constructeur
    public PatientWorkspaceFrame(
            PatientController controller,
            UserPrincipal principal
    ) {

        this.controller = controller;
        this.principal = principal;

        this.authService = ApplicationContext
                .getInstance()
                .getBean(AuthService.class);

        setTitle("DentalPro — Espace de gestion");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setMinimumSize(new Dimension(1120, 700));

        setExtendedState(JFrame.MAXIMIZED_BOTH);

        patientsView = new PatientsView(
                principal,
                this
        );

        content.setBackground(Theme.BACKGROUND);
        content.add(patientsView, PATIENTS);

        var shell = new JPanel(new BorderLayout());

        shell.setBackground(Theme.BACKGROUND);

        shell.add(
                new AppHeader(
                        principal,
                        this::handleUserMenu
                ),
                BorderLayout.NORTH
        );

        sidebar = new AppSidebar(this::navigateMain);

        shell.add(sidebar, BorderLayout.WEST);
        shell.add(content, BorderLayout.CENTER);
        shell.add(contextSidebar, BorderLayout.EAST);
        shell.add(new AppFooter(), BorderLayout.SOUTH);

        setContentPane(shell);

        configurePatientContext();

        sessionTimer = new javax.swing.Timer(
                30 * 60_000,
                event -> expireSession()
        );

        sessionTimer.setRepeats(false);
        sessionTimer.start();
    }

    // Vérifier le rôle du médecin
    private boolean isDoctor() {

        return principal.role() == RoleType.MEDECIN;
    }

    // Charger les patients
    @Override
    public PatientPageDto loadPage(
            int page,
            String search
    ) {

        return controller.loadPage(page, search);
    }

    // Charger les patients avec tri
    @Override
    public PatientPageDto loadPage(
            int page,
            String search,
            PatientSortField sortField,
            SortDirection direction,
            PatientGroupField groupField
    ) {

        return controller.loadPage(
                page,
                search,
                sortField,
                direction,
                groupField
        );
    }

    // Ajouter un patient
    @Override
    public void addPatient() {

        try {

            var doctorId = isDoctor()
                    ? principal.id()
                    : null;

            var form = PatientFormPanel.create(

                    doctorId,

                    isDoctor()
                            ? controller
                            .getAntecedentsDisponibles()
                            : java.util.List.of(),

                    request -> {

                        var created =
                                controller.save(request);

                        notifyPatientChange(
                                "Création",
                                created.nomComplet()
                        );

                        showPatients();
                    },

                    candidate -> {

                        if (!isDoctor()) {

                            throw new IllegalStateException(
                                    "Accès clinique interdit"
                            );
                        }

                        return controller.saveAntecedent(
                                candidate
                        );
                    },

                    this::showPatients
            );

            showPage("PATIENT_FORM", form);

            sidebar.select(PATIENTS);

            configureBackContext();

        } catch (RuntimeException exception) {

            Alert.error(
                    this,
                    errorMessage(
                            exception,
                            "Impossible d'ouvrir le formulaire"
                    )
            );
        }
    }

    // Modifier un patient
    @Override
    public void editPatient(long patientId) {

        try {

            var form = PatientFormPanel.edit(

                    controller.findById(patientId),

                    isDoctor()
                            ? controller
                            .getAntecedentsDisponibles()
                            : java.util.List.of(),

                    request -> {

                        var updated =
                                controller.update(request);

                        notifyPatientChange(
                                "Modification",
                                updated.nomComplet()
                        );

                        showPatients();
                    },

                    candidate -> {

                        if (!isDoctor()) {

                            throw new IllegalStateException(
                                    "Accès clinique interdit"
                            );
                        }

                        return controller.saveAntecedent(
                                candidate
                        );
                    },

                    this::showPatients
            );

            showPage("PATIENT_FORM", form);

            sidebar.select(PATIENTS);

            configureBackContext();

        } catch (RuntimeException exception) {

            Alert.error(
                    this,
                    errorMessage(
                            exception,
                            "Impossible de modifier le patient"
                    )
            );
        }
    }

    // Archiver un patient
    @Override
    public void deletePatient(long patientId) {

        if (!Alert.confirm(
                this,
                "Archiver ce patient en conservant son dossier ?"
        )) {
            return;
        }

        try {

            var patient =
                    controller.findById(patientId);

            boolean archived =
                    controller.delete(patientId);

            if (archived) {

                notifyPatientChange(
                        "Archivage",
                        patient.nomComplet()
                );

                patientsView.refresh();

            } else {

                Alert.warning(
                        this,
                        "Le patient n'a pas été archivé"
                );
            }

        } catch (RuntimeException exception) {

            Alert.error(
                    this,
                    errorMessage(
                            exception,
                            "Erreur pendant l'archivage"
                    )
            );
        }
    }

    // Afficher et restaurer les patients archivés
    private void showArchives() {

        try {

            var archived = controller.findArchived();

            if (archived.isEmpty()) {

                Alert.info(
                        this,
                        "Aucun patient archivé"
                );

                return;
            }

            var names = archived.stream()
                    .map(patient ->
                            patient.id()
                                    + " - "
                                    + patient.nomComplet()
                    )
                    .toArray(String[]::new);

            var list = new JList<>(names);

            list.setSelectionMode(
                    ListSelectionModel.SINGLE_SELECTION
            );

            var scrollPane = new JScrollPane(list);

            scrollPane.setPreferredSize(
                    new Dimension(450, 250)
            );

            int choice = JOptionPane.showConfirmDialog(
                    this,
                    scrollPane,
                    "Sélectionner un patient à restaurer",
                    JOptionPane.OK_CANCEL_OPTION
            );

            if (choice != JOptionPane.OK_OPTION) {
                return;
            }

            int index = list.getSelectedIndex();

            if (index < 0) {

                Alert.warning(
                        this,
                        "Veuillez sélectionner un patient"
                );

                return;
            }

            var patient = archived.get(index);

            boolean restored =
                    controller.restore(patient.id());

            if (restored) {

                notifyPatientChange(
                        "Restauration",
                        patient.nomComplet()
                );

                patientsView.refresh();

            } else {

                Alert.warning(
                        this,
                        "Impossible de restaurer le patient"
                );
            }

        } catch (RuntimeException exception) {

            Alert.error(
                    this,
                    errorMessage(
                            exception,
                            "Erreur pendant la restauration"
                    )
            );
        }
    }

    // Afficher une notification
    private void notifyPatientChange(
            String action,
            String patientName
    ) {

        Alert.info(
                this,
                action
                        + " enregistrée pour le patient « "
                        + patientName
                        + " »."
        );
    }

    // Afficher les détails administratifs
    @Override
    public void showDetails(long patientId) {

        showPage(
                "DETAILS",

                new PatientDetailsPanel(
                        controller.findById(patientId),
                        this::showPatients,
                        () -> showMedicalRecord(patientId),
                        () -> editPatient(patientId)
                )
        );

        configureBackContext();
    }

    // Afficher le dossier médical
    @Override
    public void showMedicalRecord(long patientId) {

        if (!isDoctor()) {

            Alert.warning(
                    this,
                    "Accès réservé au médecin"
            );

            return;
        }

        var patient = controller.findById(patientId);

        showPage(
                "RECORD",

                new MedicalRecordPanel(
                        patient,
                        this::showPatients,
                        () -> editMedicalRecord(patientId)
                )
        );

        configureBackContext();
    }

    // Modifier le dossier médical
    private void editMedicalRecord(long patientId) {

        if (!isDoctor()) {

            Alert.warning(
                    this,
                    "Accès réservé au médecin"
            );

            return;
        }

        var dossier =
                controller.getDossierMedical(patientId);

        DossierMedicalFormDialog.show(

                this,

                dossier,

                request -> {

                    controller.updateDossierMedical(
                            request
                    );

                    showMedicalRecord(patientId);
                }
        );
    }

    // Navigation principale
    private void navigateMain(String page) {

        switch (page) {

            case PATIENTS -> showPatients();
            case "AGENDA" -> showAgenda();

            case "PROFILE" -> showCurrentProfile();

            default -> showPatients();
        }
    }

    // Menu utilisateur
    private void handleUserMenu(String command) {

        if ("LOGOUT".equals(command)) {

            logout();

        } else {

            navigateMain(command);
        }
    }

    // Retourner à la liste des patients
    private void showPatients() {

        patientsView.refresh();

        cards.show(content, PATIENTS);

        sidebar.select(PATIENTS);

        configurePatientContext();
    }

    // Gestion des antécédents
    private void showAntecedents() {

        if (!isDoctor()) {

            Alert.warning(
                    this,
                    "Accès réservé au médecin"
            );

            return;
        }

        var view = new AntecedentsView(

                new AntecedentsView.Actions() {

                    @Override
                    public java.util.List<AntecedentDto> load() {

                        return controller.getAllAntecedents();
                    }

                    @Override
                    public void add() {

                        AntecedentFormDialog.show(

                                PatientWorkspaceFrame.this,

                                null,

                                item -> {

                                    controller.saveAntecedent(
                                            item
                                    );

                                    showAntecedents();
                                }
                        );
                    }

                    @Override
                    public void edit(AntecedentDto item) {

                        AntecedentFormDialog.show(

                                PatientWorkspaceFrame.this,

                                item,

                                updated -> {

                                    controller.updateAntecedent(
                                            updated
                                    );

                                    showAntecedents();
                                }
                        );
                    }

                    @Override
                    public void delete(AntecedentDto item) {

                        if (Alert.confirm(

                                PatientWorkspaceFrame.this,

                                "Supprimer l'antécédent « "
                                        + item.libelle()
                                        + " » ?"

                        )) {

                            controller.deleteAntecedent(
                                    item.id()
                            );

                            showAntecedents();
                        }
                    }

                    @Override
                    public void back() {

                        showPatients();
                    }
                }
        );

        showPage("ANTECEDENTS", view);

        configureBackContext();
    }

    // Afficher le profil utilisateur
    private void showAgenda() {
        try {
            agendaPage = new AgendaPage(principal, controller,
                    ApplicationContext.getInstance().getBean(AgendaController.class));
            showPage("AGENDA", agendaPage.view());
            sidebar.select("AGENDA");
            contextSidebar.setActions(agendaPage.contextButtons());
            contextSidebar.setVisible(true);
        } catch (RuntimeException exception) {
            Alert.error(this, errorMessage(exception, "Impossible d'ouvrir l'agenda."));
        }
    }
    private void showCurrentProfile() {

        var profile = new CurrentUserProfilePanel(

                authService,

                () -> {

                    var updatedPrincipal =
                            authService.getCurrentPrincipal();

                    var refreshed =
                            new PatientWorkspaceFrame(
                                    controller,
                                    updatedPrincipal
                            );

                    sessionTimer.stop();

                    refreshed.setVisible(true);

                    dispose();
                }
        );

        showPage("PROFILE", profile);

        sidebar.select("PROFILE");

        configureBackContext();
    }

    // Déconnexion
    private void logout() {

        if (!Alert.confirm(
                this,
                "Voulez-vous fermer votre session ?"
        )) {
            return;
        }

        sessionTimer.stop();

        authService.logout();

        dispose();

        ApplicationContext.getInstance()
                .getBean(LoginController.class)
                .showLoginView();
    }

    // Expiration de la session
    private void expireSession() {

        sessionTimer.stop();

        Alert.warning(
                this,
                "Votre session a expiré. "
                        + "Veuillez vous reconnecter."
        );

        authService.logout();

        dispose();

        ApplicationContext.getInstance()
                .getBean(LoginController.class)
                .showLoginView();
    }

    // Configurer les boutons du menu contextuel
    private void configurePatientContext() {

        var add = Theme.actionButton(
                "Nouveau patient",
                Theme.Symbol.ADD,
                true
        );

        var antecedents = Theme.actionButton(
                "Gérer les antécédents",
                Theme.Symbol.ANTECEDENT,
                false
        );

        var refresh = Theme.actionButton(
                "Actualiser la liste",
                Theme.Symbol.REFRESH,
                false
        );

        var archives = new JButton(
                "Patients archivés"
        );

        add.addActionListener(
                e -> addPatient()
        );

        antecedents.addActionListener(
                e -> showAntecedents()
        );

        refresh.addActionListener(
                e -> patientsView.refresh()
        );

        archives.addActionListener(
                e -> showArchives()
        );

        if (isDoctor()) {

            contextSidebar.setActions(
                    add,
                    antecedents,
                    refresh,
                    archives
            );

        } else {

            contextSidebar.setActions(
                    add,
                    refresh,
                    archives
            );
        }

        contextSidebar.setVisible(true);
    }

    // Bouton de retour
    private void configureBackContext() {

        var back = Theme.actionButton(
                "Retour aux patients",
                Theme.Symbol.BACK,
                false
        );

        back.addActionListener(
                e -> showPatients()
        );

        contextSidebar.setActions(back);
    }

    // Afficher une page
    private void showPage(
            String name,
            JPanel panel
    ) {

        content.add(panel, name);

        cards.show(content, name);

        content.revalidate();

        content.repaint();
    }

    // Gestion des messages d'erreur
    private String errorMessage(
            Throwable error,
            String fallback
    ) {

        var current = error;

        while (current != null) {

            if (current.getMessage() != null
                    && !current.getMessage().isBlank()) {

                return current.getMessage();
            }

            current = current.getCause();
        }

        return fallback;
    }
}