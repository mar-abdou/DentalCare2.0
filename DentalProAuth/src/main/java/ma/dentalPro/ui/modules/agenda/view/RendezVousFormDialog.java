package ma.dentalPro.ui.modules.agenda.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.text.ParseException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingUtilities;
import ma.dentalPro.dto.agenda.request.RendezVousCreateRequest;
import ma.dentalPro.dto.agenda.request.RendezVousUpdateRequest;
import ma.dentalPro.dto.agenda.response.MedecinOptionDto;
import ma.dentalPro.dto.agenda.response.RendezVousDto;
import ma.dentalPro.dto.patient.response.PatientSummaryDto;
import ma.dentalPro.ui.view.palette.Theme;

/** Formulaire de planification ou de déplacement d'un rendez-vous. */
public final class RendezVousFormDialog extends JDialog {

    private static final ZoneId ZONE = ZoneId.systemDefault();

    private final boolean creation;
    private final RendezVousDto aDeplacer;
    private final Function<String, List<PatientSummaryDto>> patientSearch;
    private final Consumer<RendezVousCreateRequest> createAction;
    private final Consumer<RendezVousUpdateRequest> updateAction;

    private final JTextField searchField = new JTextField(18);
    private final JComboBox<PatientSummaryDto> patientCombo = new JComboBox<>();
    private final JComboBox<MedecinOptionDto> medecinCombo = new JComboBox<>();
    private final JSpinner dateSpinner =
            new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.DAY_OF_MONTH));
    private final JSpinner debutSpinner =
            new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.MINUTE));
    private final JSpinner finSpinner =
            new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.MINUTE));
    private final JTextField motifField = new JTextField();
    private final JLabel formError = new JLabel(" ");
    private LocalTime dernierDebut;

    private RendezVousFormDialog(Component owner, List<MedecinOptionDto> medecins, Long medecinId,
                                 LocalDate jour, RendezVousDto aDeplacer,
                                 Function<String, List<PatientSummaryDto>> patientSearch,
                                 Consumer<RendezVousCreateRequest> createAction,
                                 Consumer<RendezVousUpdateRequest> updateAction) {
        super(SwingUtilities.getWindowAncestor(owner),
                aDeplacer == null ? "Nouveau rendez-vous" : "Déplacer le rendez-vous",
                ModalityType.APPLICATION_MODAL);
        this.creation = aDeplacer == null;
        this.aDeplacer = aDeplacer;
        this.patientSearch = patientSearch;
        this.createAction = createAction;
        this.updateAction = updateAction;

        setMinimumSize(new Dimension(780, 560));
        setSize(880, 620);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BACKGROUND);

        configurerChamps(medecins, medecinId, jour);
        add(buildHeader(), BorderLayout.NORTH);
        add(buildForm(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
    }

    /** Ouvre le formulaire de nouveau rendez-vous. */
    public static void showCreate(Component owner, List<MedecinOptionDto> medecins, Long medecinId,
                                  LocalDate jour,
                                  Function<String, List<PatientSummaryDto>> patientSearch,
                                  Consumer<RendezVousCreateRequest> action) {
        new RendezVousFormDialog(owner, medecins, medecinId, jour, null,
                patientSearch, action, null).setVisible(true);
    }

    /** Ouvre le formulaire de déplacement d'un rendez-vous existant. */
    public static void showMove(Component owner, List<MedecinOptionDto> medecins,
                                RendezVousDto rdv, Consumer<RendezVousUpdateRequest> action) {
        new RendezVousFormDialog(owner, medecins, rdv.idMedecin(), rdv.debut().toLocalDate(),
                rdv, null, null, action).setVisible(true);
    }

    // ------------------------- construction -------------------------

    private void configurerChamps(List<MedecinOptionDto> medecins, Long medecinId, LocalDate jour) {
        for (var medecin : medecins) medecinCombo.addItem(medecin);
        selectionnerMedecin(medecinId);
        medecinCombo.setFont(Theme.fieldFont());
        medecinCombo.setPreferredSize(new Dimension(300, 44));

        styleSpinner(dateSpinner, "dd/MM/yyyy");
        styleSpinner(debutSpinner, "HH:mm");
        styleSpinner(finSpinner, "HH:mm");
        setDate(dateSpinner, jour);
        if (creation) {
            setTime(debutSpinner, LocalTime.of(9, 0));
            setTime(finSpinner, LocalTime.of(9, 30));
        } else {
            setTime(debutSpinner, aDeplacer.debut().toLocalTime());
            setTime(finSpinner, aDeplacer.fin().toLocalTime());
            motifField.setText(aDeplacer.motif() == null ? "" : aDeplacer.motif());
        }
        dernierDebut = heure(debutSpinner);
        // Quand on change l'heure de début, la fin suit en gardant la même durée.
        debutSpinner.addChangeListener(event -> {
            var nouveau = heure(debutSpinner);
            var duree = Duration.between(dernierDebut, heure(finSpinner));
            if (duree.isZero() || duree.isNegative()) duree = Duration.ofMinutes(30);
            setTime(finSpinner, nouveau.plus(duree));
            dernierDebut = nouveau;
        });

        motifField.setFont(Theme.fieldFont());
        motifField.putClientProperty("JTextField.placeholderText", "Ex. : soin de carie, contrôle...");
        motifField.setPreferredSize(new Dimension(300, 44));

        searchField.setFont(Theme.fieldFont());
        searchField.putClientProperty("JTextField.placeholderText", "Nom du patient");
        patientCombo.setFont(Theme.fieldFont());
        patientCombo.setPreferredSize(new Dimension(300, 44));
        patientCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof PatientSummaryDto patient) {
                    var dossier = patient.numeroDossier() == null ? "" : "  —  " + patient.numeroDossier();
                    setText(patient.nomComplet() + dossier);
                } else {
                    setText("Recherchez puis sélectionnez un patient");
                }
                return this;
            }
        });
    }

    private JPanel buildHeader() {
        var header = new JPanel(new BorderLayout(Theme.SPACE_MD, 0));
        header.setBackground(Theme.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(18, Theme.SPACE_LG, 18, Theme.SPACE_LG)));
        var title = new JLabel(creation ? "Planifier un rendez-vous" : "Déplacer le rendez-vous",
                Theme.symbol(Theme.Symbol.APPOINTMENT, 28, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.font(java.awt.Font.BOLD, 28));
        title.setForeground(Theme.TEXT);
        header.add(title, BorderLayout.WEST);
        return header;
    }

    private JPanel buildForm() {
        var page = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        page.setBackground(Theme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_LG, Theme.SPACE_LG, Theme.SPACE_LG, Theme.SPACE_LG));

        var card = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());

        var fields = new JPanel(new GridLayout(2, 2, Theme.SPACE_LG, Theme.SPACE_MD));
        fields.setOpaque(false);
        fields.add(fieldBlock("Patient *", Theme.Symbol.PATIENT, buildPatientPart()));
        fields.add(fieldBlock("Médecin *", Theme.Symbol.CONSULTATION, medecinCombo));
        fields.add(fieldBlock("Date *", Theme.Symbol.CALENDAR, dateSpinner));
        var heures = new JPanel(new GridLayout(1, 2, Theme.SPACE_SM, 0));
        heures.setOpaque(false);
        heures.add(fieldBlock("Début *", Theme.Symbol.CLOCK, debutSpinner));
        heures.add(fieldBlock("Fin *", Theme.Symbol.CLOCK, finSpinner));
        fields.add(heures);
        card.add(fields, BorderLayout.NORTH);

        var motifWrap = new JPanel(new BorderLayout());
        motifWrap.setOpaque(false);
        motifWrap.add(fieldBlock("Motif (facultatif)", Theme.Symbol.DETAILS, motifField),
                BorderLayout.NORTH);
        card.add(motifWrap, BorderLayout.CENTER);

        page.add(card, BorderLayout.CENTER);
        formError.setForeground(Theme.ERROR);
        formError.setFont(Theme.errorFont());
        page.add(formError, BorderLayout.SOUTH);
        return page;
    }

    private JComponent buildPatientPart() {
        if (!creation) {
            var label = new JLabel(aDeplacer.patientNomComplet());
            label.setFont(Theme.font(java.awt.Font.BOLD, 17));
            label.setForeground(Theme.PRIMARY);
            return label;
        }
        var panel = new JPanel(new GridLayout(2, 1, 0, Theme.SPACE_XS));
        panel.setOpaque(false);
        var line = new JPanel(new BorderLayout(Theme.SPACE_XS, 0));
        line.setOpaque(false);
        var search = Theme.actionButton("Chercher", Theme.Symbol.SEARCH, false);
        search.addActionListener(event -> chercherPatients());
        searchField.addActionListener(event -> chercherPatients());
        line.add(searchField, BorderLayout.CENTER);
        line.add(search, BorderLayout.EAST);
        panel.add(line);
        panel.add(patientCombo);
        return panel;
    }

    private JPanel buildFooter() {
        var footer = new JPanel(new BorderLayout());
        footer.setBackground(Theme.SURFACE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(12, Theme.SPACE_LG, 12, Theme.SPACE_LG)));
        var hint = new JLabel("* Champs obligatoires");
        hint.setForeground(Theme.TEXT_MUTED);
        footer.add(hint, BorderLayout.WEST);

        var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_SM, 0));
        actions.setOpaque(false);
        var cancel = Theme.actionButton("Annuler", Theme.Symbol.CANCEL_ACTION, false);
        var save = Theme.actionButton(creation ? "Planifier" : "Déplacer",
                creation ? Theme.Symbol.ADD : Theme.Symbol.SAVE, true);
        cancel.addActionListener(event -> dispose());
        save.addActionListener(event -> save());
        actions.add(cancel);
        actions.add(save);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private JPanel fieldBlock(String label, Theme.Symbol symbol, Component field) {
        var block = new JPanel(new BorderLayout(0, Theme.SPACE_XS));
        block.setOpaque(false);
        var caption = new JLabel(label, Theme.symbol(symbol, 16, Theme.PRIMARY), JLabel.LEFT);
        caption.setFont(Theme.font(java.awt.Font.BOLD, 14));
        caption.setIconTextGap(Theme.SPACE_XS);
        block.add(caption, BorderLayout.NORTH);
        block.add(field, BorderLayout.CENTER);
        return block;
    }

    // ------------------------- comportement -------------------------

    private void chercherPatients() {
        formError.setText(" ");
        try {
            var resultats = patientSearch.apply(searchField.getText().trim());
            patientCombo.removeAllItems();
            resultats.forEach(patientCombo::addItem);
            if (resultats.isEmpty()) formError.setText("Aucun patient trouvé pour cette recherche.");
        } catch (RuntimeException exception) {
            formError.setText(message(exception));
        }
    }

    private void save() {
        formError.setText(" ");
        try {
            var plage = lirePlage();
            var medecin = (MedecinOptionDto) medecinCombo.getSelectedItem();
            if (medecin == null) throw new IllegalArgumentException("Choisissez un médecin.");
            var texte = motifField.getText().trim();
            var motif = texte.isEmpty() ? null : texte;

            if (creation) {
                var patient = (PatientSummaryDto) patientCombo.getSelectedItem();
                if (patient == null) {
                    throw new IllegalArgumentException("Recherchez puis sélectionnez un patient.");
                }
                createAction.accept(new RendezVousCreateRequest(
                        patient.id(), medecin.id(), plage[0], plage[1], motif));
            } else {
                updateAction.accept(new RendezVousUpdateRequest(
                        aDeplacer.id(), medecin.id(), plage[0], plage[1], motif));
            }
            dispose();
        } catch (RuntimeException exception) {
            // Le formulaire reste ouvert et les saisies sont conservées.
            formError.setText(message(exception));
        }
    }

    private LocalDateTime[] lirePlage() {
        try {
            dateSpinner.commitEdit();
            debutSpinner.commitEdit();
            finSpinner.commitEdit();
        } catch (ParseException exception) {
            throw new IllegalArgumentException(
                    "La date ou l'heure saisie est invalide (format attendu : HH:mm).");
        }
        var date = toLocal(dateSpinner).toLocalDate();
        var debut = LocalDateTime.of(date, heure(debutSpinner));
        var fin = LocalDateTime.of(date, heure(finSpinner));
        if (!fin.isAfter(debut)) {
            throw new IllegalArgumentException("La fin doit être postérieure au début.");
        }
        return new LocalDateTime[] {debut, fin};
    }

    private void selectionnerMedecin(Long id) {
        for (int i = 0; i < medecinCombo.getItemCount(); i++) {
            if (medecinCombo.getItemAt(i).id().equals(id)) {
                medecinCombo.setSelectedIndex(i);
                return;
            }
        }
    }

    // ------------------------- utilitaires -------------------------

    private static void styleSpinner(JSpinner spinner, String pattern) {
        spinner.setEditor(new JSpinner.DateEditor(spinner, pattern));
        ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField().setFont(Theme.fieldFont());
        spinner.setPreferredSize(new Dimension(160, 44));
    }

    private static void setDate(JSpinner spinner, LocalDate date) {
        spinner.setValue(Date.from(date.atStartOfDay(ZONE).toInstant()));
    }

    private static void setTime(JSpinner spinner, LocalTime time) {
        spinner.setValue(Date.from(LocalDate.now().atTime(time).atZone(ZONE).toInstant()));
    }

    private static LocalDateTime toLocal(JSpinner spinner) {
        return ((Date) spinner.getValue()).toInstant().atZone(ZONE).toLocalDateTime();
    }

    private static LocalTime heure(JSpinner spinner) {
        return toLocal(spinner).toLocalTime().withSecond(0).withNano(0);
    }

    private String message(Throwable error) {
        var current = error;
        while (current != null) {
            if (current.getMessage() != null && !current.getMessage().isBlank()) {
                return current.getMessage();
            }
            current = current.getCause();
        }
        return "Une erreur est survenue.";
    }
}
