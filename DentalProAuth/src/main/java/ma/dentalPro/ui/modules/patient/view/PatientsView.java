package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;

import ma.dentalPro.domain.enums.RoleType;

import ma.dentalPro.dto.patient.request.PatientGroupField;
import ma.dentalPro.dto.patient.request.PatientSortField;
import ma.dentalPro.dto.patient.request.SortDirection;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.patient.response.PatientSummaryDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;

import ma.dentalPro.ui.modules.patient.model.PatientTableModel;

import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.combos.CustomEnumComboBox;
import ma.dentalPro.ui.view.palette.table.DynamicDataTable;

public class PatientsView extends JPanel {

    public interface Actions {

        PatientPageDto loadPage(
                int page,
                String recherche
        );

        default PatientPageDto loadPage(
                int page,
                String recherche,
                PatientSortField sortField,
                SortDirection direction,
                PatientGroupField groupField
        ) {

            return loadPage(page, recherche);
        }

        void addPatient();

        void editPatient(long patientId);

        void deletePatient(long patientId);

        void showDetails(long patientId);

        void showMedicalRecord(long patientId);
    }

    private final Actions actions;

    private final PatientTableModel model =
            new PatientTableModel();

    private final DynamicDataTable dataTable =
            new DynamicDataTable(model);

    private final JTextField searchField =
            new JTextField(24);

    private final JLabel pageLabel =
            new JLabel();

    private final JButton previousButton =
            Theme.actionButton(
                    "Précédent",
                    Theme.Symbol.PREVIOUS,
                    false
            );

    private final JButton nextButton =
            Theme.actionButton(
                    "Suivant",
                    Theme.Symbol.NEXT,
                    false
            );

    private final JButton editButton =
            Theme.actionButton(
                    "Modifier",
                    Theme.Symbol.EDIT,
                    false
            );

    private final JButton deleteButton =
            Theme.actionButton(
                    "Archiver",
                    Theme.Symbol.DELETE,
                    false
            );

    private final JButton detailsButton =
            Theme.actionButton(
                    "Voir le profil",
                    Theme.Symbol.DETAILS,
                    false
            );

    private final JButton recordButton =
            Theme.actionButton(
                    "Dossier médical",
                    Theme.Symbol.DOSSIER,
                    false
            );

    private final CustomEnumComboBox<PatientSortField>
            sortField = new CustomEnumComboBox<>(
            PatientSortField.class,
            "Trier par"
    );

    private final CustomEnumComboBox<SortDirection>
            sortDirection = new CustomEnumComboBox<>(
            SortDirection.class,
            "Ordre"
    );

    private final CustomEnumComboBox<PatientGroupField>
            groupField = new CustomEnumComboBox<>(
            PatientGroupField.class,
            "Grouper par"
    );

    private int page = 0;

    // Constructeur
    public PatientsView(
            UserPrincipal principal,
            Actions actions
    ) {

        this.actions = actions;

        // Masquer le dossier médical pour la secrétaire
        recordButton.setVisible(
                principal.role() == RoleType.MEDECIN
        );

        setLayout(
                new BorderLayout(
                        Theme.SPACE_MD,
                        Theme.SPACE_MD
                )
        );

        setBackground(Theme.BACKGROUND);

        setBorder(
                BorderFactory.createEmptyBorder(
                        Theme.SPACE_MD,
                        Theme.SPACE_LG,
                        Theme.SPACE_LG,
                        Theme.SPACE_LG
                )
        );

        sortField.setSelectedEnum(
                PatientSortField.NOM
        );

        sortDirection.setSelectedEnum(
                SortDirection.ASCENDANT
        );

        groupField.setSelectedEnum(
                PatientGroupField.AUCUN
        );

        add(
                buildHeader(principal),
                BorderLayout.NORTH
        );

        add(
                buildTable(),
                BorderLayout.CENTER
        );

        add(
                buildFooter(),
                BorderLayout.SOUTH
        );

        refresh();
    }

    // Actualiser la liste des patients
    public void refresh() {

        try {

            var result = actions.loadPage(
                    page,
                    searchField.getText(),
                    sortField.getSelectedEnum(),
                    sortDirection.getSelectedEnum(),
                    groupField.getSelectedEnum()
            );

            page = result.page();

            model.setPatients(result.patients());

            pageLabel.setText(
                    "Page "
                            + (page + 1)
                            + " / "
                            + result.totalPages()
                            + "  •  "
                            + result.totalElements()
                            + " patient(s)"
            );

            previousButton.setEnabled(page > 0);

            nextButton.setEnabled(
                    page + 1 < result.totalPages()
            );

            updateActions();

        } catch (RuntimeException exception) {

            Alert.error(
                    this,
                    "Impossible de charger les patients : "
                            + exception.getMessage()
            );
        }
    }

    // Adapter la densité du tableau
    public void setComfortableDensity(
            boolean comfortable
    ) {

        dataTable.setTargetVisibleRows(
                comfortable ? 9 : 12
        );
    }

    // Construire la partie supérieure
    private JPanel buildHeader(
            UserPrincipal principal
    ) {

        var wrapper =
                new JPanel(new BorderLayout());

        wrapper.setOpaque(false);

        var title = new JLabel(
                "Patients",
                Theme.symbol(
                        Theme.Symbol.PATIENT,
                        29,
                        Theme.ACCENT
                ),
                JLabel.LEFT
        );

        title.setFont(Theme.titleFont());

        title.setForeground(Theme.TEXT);

        var role = principal.role() == null
                ? "UTILISATEUR"
                : principal.role().name();

        var session = new JLabel(
                "Espace "
                        + role
                        + "  •  Gestion et suivi des patients"
        );

        session.setFont(
                Theme.font(Font.BOLD, 15)
        );

        session.setForeground(Theme.PRIMARY);

        wrapper.add(
                title,
                BorderLayout.WEST
        );

        wrapper.add(
                session,
                BorderLayout.EAST
        );

        var tools = new JPanel(
                new GridLayout(
                        2,
                        1,
                        0,
                        Theme.SPACE_XS
                )
        );

        tools.setOpaque(false);

        var searchLine = new JPanel(
                new FlowLayout(
                        FlowLayout.LEFT,
                        Theme.SPACE_SM,
                        Theme.SPACE_XS
                )
        );

        searchLine.setOpaque(false);

        // Recherche multicritère
        searchField.putClientProperty(
                "JTextField.placeholderText",
                "Nom, prénom, téléphone ou identifiant"
        );

        searchField.addActionListener(event -> {

            page = 0;

            refresh();
        });

        var search = Theme.actionButton(
                "Rechercher",
                Theme.Symbol.SEARCH,
                false
        );

        search.addActionListener(event -> {

            page = 0;

            refresh();
        });

        var add = Theme.actionButton(
                "Nouveau patient",
                Theme.Symbol.ADD,
                true
        );

        add.addActionListener(
                event -> actions.addPatient()
        );

        searchLine.add(searchField);
        searchLine.add(search);
        searchLine.add(add);

        tools.add(searchLine);

        // Options de tri et regroupement
        var optionsLine = new JPanel(
                new FlowLayout(
                        FlowLayout.LEFT,
                        Theme.SPACE_SM,
                        0
                )
        );

        optionsLine.setOpaque(false);

        configureOption(sortField, 170);

        configureOption(sortDirection, 160);

        configureOption(groupField, 170);

        optionsLine.add(
                new JLabel("Organisation globale :")
        );

        optionsLine.add(sortField);

        optionsLine.add(sortDirection);

        optionsLine.add(groupField);

        tools.add(optionsLine);

        wrapper.add(
                tools,
                BorderLayout.SOUTH
        );

        return wrapper;
    }

    // Construire le tableau
    private DynamicDataTable buildTable() {

        var table = dataTable.getTable();

        dataTable.setTargetVisibleRows(10);

        table.getSelectionModel()
                .addListSelectionListener(
                        event -> updateActions()
                );

        table.addMouseListener(
                new MouseAdapter() {

                    @Override
                    public void mouseClicked(
                            MouseEvent event
                    ) {

                        if (event.getClickCount() == 2
                                && selectedPatient() != null) {

                            actions.showDetails(
                                    selectedPatient().id()
                            );
                        }
                    }
                }
        );

        return dataTable;
    }

    // Construire la partie inférieure
    private JPanel buildFooter() {

        var footer =
                new JPanel(new BorderLayout());

        footer.setOpaque(false);

        var actionsPanel = new JPanel(
                new FlowLayout(
                        FlowLayout.LEFT,
                        Theme.SPACE_SM,
                        0
                )
        );

        actionsPanel.setOpaque(false);

        // Modifier
        editButton.addActionListener(
                event -> withSelectedPatient(
                        "Modifier",
                        patient -> actions.editPatient(
                                patient.id()
                        )
                )
        );

        // Archiver
        deleteButton.addActionListener(
                event -> withSelectedPatient(
                        "Archiver",
                        patient -> actions.deletePatient(
                                patient.id()
                        )
                )
        );

        // Consulter le profil administratif
        detailsButton.addActionListener(
                event -> withSelectedPatient(
                        "Voir le profil",
                        patient -> actions.showDetails(
                                patient.id()
                        )
                )
        );

        // Consulter le dossier médical
        recordButton.addActionListener(
                event -> withSelectedPatient(
                        "Dossier médical",
                        patient -> actions.showMedicalRecord(
                                patient.id()
                        )
                )
        );

        actionsPanel.add(detailsButton);

        actionsPanel.add(editButton);

        actionsPanel.add(deleteButton);

        actionsPanel.add(recordButton);

        // Pagination
        var pagination = new JPanel(
                new FlowLayout(
                        FlowLayout.RIGHT,
                        Theme.SPACE_SM,
                        0
                )
        );

        pagination.setOpaque(false);

        previousButton.addActionListener(event -> {

            if (page > 0) {

                page--;

                refresh();
            }
        });

        nextButton.addActionListener(event -> {

            page++;

            refresh();
        });

        pagination.add(previousButton);

        pagination.add(pageLabel);

        pagination.add(nextButton);

        footer.add(
                actionsPanel,
                BorderLayout.WEST
        );

        footer.add(
                pagination,
                BorderLayout.EAST
        );

        return footer;
    }

    // Récupérer le patient sélectionné
    private PatientSummaryDto selectedPatient() {

        return model.getPatientAt(
                dataTable.selectedModelRow()
        );
    }

    // Activer les boutons selon la sélection
    private void updateActions() {

        boolean enabled =
                selectedPatient() != null;

        editButton.setEnabled(enabled);

        deleteButton.setEnabled(enabled);

        detailsButton.setEnabled(enabled);

        recordButton.setEnabled(
                enabled && recordButton.isVisible()
        );

        var hint = enabled

                ? "Action sur le patient sélectionné"

                : "Sélectionnez d'abord une ligne du tableau";

        editButton.setToolTipText(hint);

        deleteButton.setToolTipText(hint);

        detailsButton.setToolTipText(hint);

        recordButton.setToolTipText(hint);
    }

    // Configurer les listes de tri
    private <E extends Enum<E>> void configureOption(
            CustomEnumComboBox<E> combo,
            int width
    ) {

        combo.setPreferredFieldSize(
                width,
                Theme.FIELD_HEIGHT
        );

        combo.addActionListener(event -> {

            page = 0;

            refresh();
        });
    }

    // Exécuter une action sur le patient sélectionné
    private void withSelectedPatient(

            String action,

            java.util.function.Consumer<PatientSummaryDto>
                    consumer

    ) {

        var patient = selectedPatient();

        if (patient == null) {

            Alert.warning(
                    this,
                    "L'action « "
                            + action
                            + " » nécessite de sélectionner "
                            + "une ligne du tableau."
            );

            return;
        }

        consumer.accept(patient);
    }
}