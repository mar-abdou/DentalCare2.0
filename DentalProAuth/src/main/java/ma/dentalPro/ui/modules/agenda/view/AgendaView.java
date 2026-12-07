package ma.dentalPro.ui.modules.agenda.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.enums.StatutRdv;
import ma.dentalPro.dto.agenda.response.MedecinOptionDto;
import ma.dentalPro.dto.agenda.response.RendezVousDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.agenda.model.RendezVousTableModel;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.table.DynamicDataTable;

/** Agenda d'un médecin pour une journée : rendez-vous, statuts et actions. */
public class AgendaView extends JPanel {

    /** Ce que l'écran demande à son environnement (la fenêtre principale l'implémente). */
    public interface Actions {
        List<MedecinOptionDto> chargerMedecins();

        List<RendezVousDto> chargerJour(Long idMedecin, LocalDate jour);

        /** Ouvre le formulaire de nouveau rendez-vous. */
        void planifier(Long idMedecin, LocalDate jour);

        /** Ouvre le formulaire de déplacement d'un rendez-vous. */
        void deplacer(RendezVousDto rdv);

        RendezVousDto changerStatut(Long idRdv, StatutRdv nouveauStatut);
    }

    private static final DateTimeFormatter JOUR_FORMAT =
            DateTimeFormatter.ofPattern("EEEE dd MMMM uuuu", Locale.FRENCH);

    private final Actions actions;
    private final RendezVousTableModel model = new RendezVousTableModel();
    private final DynamicDataTable dataTable = new DynamicDataTable(model);
    private final JComboBox<MedecinOptionDto> medecinCombo = new JComboBox<>();
    private final JLabel jourLabel = new JLabel("", JLabel.CENTER);
    private final JLabel compteurLabel = new JLabel();

    private final JButton newButton = Theme.actionButton("Nouveau RDV", Theme.Symbol.APPOINTMENT, true);
    private final JButton moveButton = Theme.actionButton("Déplacer", Theme.Symbol.EDIT, false);
    private final JButton confirmButton = Theme.actionButton("Confirmer", Theme.Symbol.INSURANCE, false);
    private final JButton arrivedButton = Theme.actionButton("Arrivée", Theme.Symbol.CLOCK, false);
    private final JButton startButton = Theme.actionButton("Démarrer", Theme.Symbol.CONSULTATION, false);
    private final JButton absentButton = Theme.actionButton("Absent", Theme.Symbol.CANCEL_ACTION, false);
    private final JButton cancelButton = Theme.actionButton("Annuler le RDV", Theme.Symbol.CANCEL_CIRCLE, false);
    private final JButton refreshButton = Theme.actionButton("Actualiser", Theme.Symbol.REFRESH, false);

    private LocalDate jour = LocalDate.now();

    public AgendaView(UserPrincipal principal, Actions actions) {
        this.actions = actions;
        setLayout(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_MD, Theme.SPACE_LG, Theme.SPACE_LG, Theme.SPACE_LG));
        add(buildHeader(principal), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        chargerMedecins(principal);
        // Le listener est ajouté après le remplissage pour ne pas recharger à chaque ajout.
        medecinCombo.addActionListener(event -> refresh());
        refresh();
    }

    // ------------------------- API publique -------------------------

    public Long getSelectedMedecinId() {
        var item = (MedecinOptionDto) medecinCombo.getSelectedItem();
        return item == null ? null : item.id();
    }

    public LocalDate getJour() {
        return jour;
    }

    /** Recharge les rendez-vous du médecin et du jour sélectionnés. */
    public void refresh() {
        jourLabel.setText(capitaliser(JOUR_FORMAT.format(jour)));
        var idMedecin = getSelectedMedecinId();
        if (idMedecin == null) {
            model.setRendezVous(List.of());
            compteurLabel.setText("Aucun médecin disponible");
            updateActions();
            return;
        }
        try {
            var liste = actions.chargerJour(idMedecin, jour);
            model.setRendezVous(liste);
            compteurLabel.setText(liste.size() + " rendez-vous");
        } catch (RuntimeException exception) {
            Alert.error(this, message(exception, "Impossible de charger l'agenda."));
        }
        updateActions();
    }

    // ------------------------- construction -------------------------

    private JPanel buildHeader(UserPrincipal principal) {
        var wrapper = new JPanel(new BorderLayout(0, Theme.SPACE_SM));
        wrapper.setOpaque(false);

        var top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        var title = new JLabel("Agenda", Theme.symbol(Theme.Symbol.CALENDAR, 29, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.titleFont());
        title.setForeground(Theme.TEXT);
        var role = principal.role() == null ? "UTILISATEUR" : principal.role().name();
        var session = new JLabel("Espace " + role + "  •  Rendez-vous et file d'attente");
        session.setFont(Theme.font(java.awt.Font.BOLD, 15));
        session.setForeground(Theme.PRIMARY);
        top.add(title, BorderLayout.WEST);
        top.add(session, BorderLayout.EAST);

        var tools = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, Theme.SPACE_XS));
        tools.setOpaque(false);
        medecinCombo.setFont(Theme.fieldFont());
        medecinCombo.setPreferredSize(new Dimension(300, 44));
        var previous = Theme.actionButton("Jour précédent", Theme.Symbol.PREVIOUS, false);
        var today = Theme.actionButton("Aujourd'hui", Theme.Symbol.CALENDAR, false);
        var next = Theme.actionButton("Jour suivant", Theme.Symbol.NEXT, false);
        previous.addActionListener(event -> changerJour(jour.minusDays(1)));
        today.addActionListener(event -> changerJour(LocalDate.now()));
        next.addActionListener(event -> changerJour(jour.plusDays(1)));
        jourLabel.setFont(Theme.font(java.awt.Font.BOLD, 17));
        jourLabel.setForeground(Theme.PRIMARY);
        jourLabel.setPreferredSize(new Dimension(280, 30));
        compteurLabel.setFont(Theme.font(java.awt.Font.PLAIN, 14));
        compteurLabel.setForeground(Theme.TEXT_MUTED);

        tools.add(new JLabel("Médecin :"));
        tools.add(medecinCombo);
        tools.add(previous);
        tools.add(jourLabel);
        tools.add(next);
        tools.add(today);
        tools.add(compteurLabel);

        wrapper.add(top, BorderLayout.NORTH);
        wrapper.add(tools, BorderLayout.CENTER);
        return wrapper;
    }

    private DynamicDataTable buildTable() {
        dataTable.setTargetVisibleRows(10);
        dataTable.getTable().getSelectionModel()
                .addListSelectionListener(event -> updateActions());
        return dataTable;
    }

    private JPanel buildFooter() {
        var footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        var grid = new JPanel(new GridLayout(2, 4, Theme.SPACE_SM, Theme.SPACE_SM));
        grid.setOpaque(false);

        newButton.addActionListener(event -> {
            var idMedecin = getSelectedMedecinId();
            if (idMedecin == null) {
                Alert.warning(this, "Choisissez d'abord un médecin.");
                return;
            }
            actions.planifier(idMedecin, jour);
        });
        moveButton.addActionListener(event -> withSelected(actions::deplacer));
        confirmButton.addActionListener(event -> changer(StatutRdv.CONFIRME, null));
        arrivedButton.addActionListener(event -> changer(StatutRdv.ARRIVE, null));
        startButton.addActionListener(event -> changer(StatutRdv.EN_COURS, null));
        absentButton.addActionListener(event ->
                changer(StatutRdv.ABSENT, "Marquer ce patient comme absent ?"));
        cancelButton.addActionListener(event ->
                changer(StatutRdv.ANNULE, "Annuler ce rendez-vous ?"));
        refreshButton.addActionListener(event -> refresh());

        grid.add(newButton);
        grid.add(moveButton);
        grid.add(confirmButton);
        grid.add(arrivedButton);
        grid.add(startButton);
        grid.add(absentButton);
        grid.add(cancelButton);
        grid.add(refreshButton);
        footer.add(grid, BorderLayout.WEST);
        return footer;
    }

    // ------------------------- comportement -------------------------

    private void chargerMedecins(UserPrincipal principal) {
        try {
            for (var medecin : actions.chargerMedecins()) medecinCombo.addItem(medecin);
        } catch (RuntimeException exception) {
            Alert.error(this, message(exception, "Impossible de charger la liste des médecins."));
            return;
        }
        // Un médecin connecté voit d'abord son propre agenda.
        if (principal.role() == RoleType.MEDECIN) {
            for (int i = 0; i < medecinCombo.getItemCount(); i++) {
                if (medecinCombo.getItemAt(i).id().equals(principal.id())) {
                    medecinCombo.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    private void changerJour(LocalDate nouveauJour) {
        jour = nouveauJour;
        refresh();
    }

    private void changer(StatutRdv cible, String confirmation) {
        withSelected(rdv -> {
            if (confirmation != null
                    && !Alert.confirm(this, confirmation + "\n" + rdv.patientNomComplet())) {
                return;
            }
            try {
                actions.changerStatut(rdv.id(), cible);
                refresh();
            } catch (RuntimeException exception) {
                Alert.error(this, message(exception, "Impossible de modifier le rendez-vous."));
            }
        });
    }

    private RendezVousDto selectedRdv() {
        return model.getRendezVousAt(dataTable.selectedModelRow());
    }

    private void withSelected(Consumer<RendezVousDto> consumer) {
        var rdv = selectedRdv();
        if (rdv == null) {
            Alert.warning(this, "Sélectionnez d'abord un rendez-vous dans le tableau.");
            return;
        }
        consumer.accept(rdv);
    }

    /** Active seulement les boutons permis par le statut du rendez-vous sélectionné. */
    private void updateActions() {
        var rdv = selectedRdv();
        var statut = rdv == null ? null : rdv.statut();
        newButton.setEnabled(getSelectedMedecinId() != null);
        moveButton.setEnabled(statut != null && statut.peutEtreModifie());
        confirmButton.setEnabled(statut != null && statut.peutPasserA(StatutRdv.CONFIRME));
        arrivedButton.setEnabled(statut != null && statut.peutPasserA(StatutRdv.ARRIVE));
        startButton.setEnabled(statut != null && statut.peutPasserA(StatutRdv.EN_COURS));
        absentButton.setEnabled(statut != null && statut.peutPasserA(StatutRdv.ABSENT));
        cancelButton.setEnabled(statut != null && statut.peutPasserA(StatutRdv.ANNULE));

        var hint = rdv == null ? "Sélectionnez d'abord un rendez-vous dans le tableau" : null;
        for (var button : List.of(moveButton, confirmButton, arrivedButton,
                startButton, absentButton, cancelButton)) {
            button.setToolTipText(hint);
        }
    }

    private String capitaliser(String texte) {
        return texte == null || texte.isEmpty()
                ? "" : Character.toUpperCase(texte.charAt(0)) + texte.substring(1);
    }

    private String message(Throwable error, String fallback) {
        var current = error;
        while (current != null) {
            if (current.getMessage() != null && !current.getMessage().isBlank()) {
                return current.getMessage();
            }
            current = current.getCause();
        }
        return fallback;
    }
}