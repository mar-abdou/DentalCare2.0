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
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingUtilities;
import ma.dentalPro.dto.agenda.request.IndisponibiliteCreateRequest;
import ma.dentalPro.dto.agenda.response.MedecinOptionDto;
import ma.dentalPro.ui.view.palette.Theme;

/** Formulaire de déclaration d'une indisponibilité d'un médecin. */
public final class IndisponibiliteFormDialog extends JDialog {

    private static final ZoneId ZONE = ZoneId.systemDefault();
    private static final String FORMAT = "dd/MM/yyyy HH:mm";

    private final MedecinOptionDto medecin;
    private final Consumer<IndisponibiliteCreateRequest> action;

    private final JSpinner debutSpinner =
            new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.MINUTE));
    private final JSpinner finSpinner =
            new JSpinner(new SpinnerDateModel(new Date(), null, null, Calendar.MINUTE));
    private final JTextField motifField = new JTextField();
    private final JLabel formError = new JLabel(" ");
    private LocalDateTime dernierDebut;

    private IndisponibiliteFormDialog(Component owner, MedecinOptionDto medecin, LocalDate jour,
                                      Consumer<IndisponibiliteCreateRequest> action) {
        super(SwingUtilities.getWindowAncestor(owner), "Déclarer une indisponibilité",
                ModalityType.APPLICATION_MODAL);
        this.medecin = medecin;
        this.action = action;

        setMinimumSize(new Dimension(720, 500));
        setSize(820, 560);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BACKGROUND);

        configurerChamps(jour);
        add(buildHeader(), BorderLayout.NORTH);
        add(buildForm(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
    }

    public static void show(Component owner, MedecinOptionDto medecin, LocalDate jour,
                            Consumer<IndisponibiliteCreateRequest> action) {
        new IndisponibiliteFormDialog(owner, medecin, jour, action).setVisible(true);
    }

    // ------------------------- construction -------------------------

    private void configurerChamps(LocalDate jour) {
        styleSpinner(debutSpinner);
        styleSpinner(finSpinner);
        debutSpinner.setValue(toDate(jour.atTime(13, 0)));
        finSpinner.setValue(toDate(jour.atTime(14, 0)));
        dernierDebut = minutes(debutSpinner);
        // Quand on change le début, la fin suit en gardant la même durée.
        debutSpinner.addChangeListener(event -> {
            var nouveau = minutes(debutSpinner);
            var duree = Duration.between(dernierDebut, minutes(finSpinner));
            if (duree.isZero() || duree.isNegative()) duree = Duration.ofHours(1);
            finSpinner.setValue(toDate(nouveau.plus(duree)));
            dernierDebut = nouveau;
        });

        motifField.setFont(Theme.fieldFont());
        motifField.putClientProperty("JTextField.placeholderText", "Ex. : congés, formation, pause...");
        motifField.setPreferredSize(new Dimension(300, 44));
    }

    private JPanel buildHeader() {
        var header = new JPanel(new BorderLayout(Theme.SPACE_MD, 0));
        header.setBackground(Theme.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(18, Theme.SPACE_LG, 18, Theme.SPACE_LG)));
        var title = new JLabel("Déclarer une indisponibilité",
                Theme.symbol(Theme.Symbol.CLOCK, 28, Theme.ACCENT), JLabel.LEFT);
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

        var fields = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_MD));
        fields.setOpaque(false);

        var nom = new JLabel(medecin.nomComplet());
        nom.setFont(Theme.font(java.awt.Font.BOLD, 17));
        nom.setForeground(Theme.PRIMARY);
        fields.add(fieldBlock("Médecin", Theme.Symbol.CONSULTATION, nom));

        var plage = new JPanel(new GridLayout(1, 2, Theme.SPACE_LG, 0));
        plage.setOpaque(false);
        plage.add(fieldBlock("Début *", Theme.Symbol.CALENDAR, debutSpinner));
        plage.add(fieldBlock("Fin *", Theme.Symbol.CALENDAR, finSpinner));
        fields.add(plage);

        fields.add(fieldBlock("Motif (facultatif)", Theme.Symbol.DETAILS, motifField));
        card.add(fields, BorderLayout.NORTH);

        var hint = new JLabel("<html>Les rendez-vous déjà pris sur cette plage ne sont pas annulés : "
                + "ils vous seront signalés pour être déplacés.</html>");
        hint.setFont(Theme.font(java.awt.Font.PLAIN, 14));
        hint.setForeground(Theme.TEXT_MUTED);
        card.add(hint, BorderLayout.SOUTH);

        page.add(card, BorderLayout.CENTER);
        formError.setForeground(Theme.ERROR);
        formError.setFont(Theme.errorFont());
        page.add(formError, BorderLayout.SOUTH);
        return page;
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
        var save = Theme.actionButton("Enregistrer", Theme.Symbol.SAVE, true);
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

    private void save() {
        formError.setText(" ");
        try {
            try {
                debutSpinner.commitEdit();
                finSpinner.commitEdit();
            } catch (ParseException exception) {
                throw new IllegalArgumentException(
                        "La date ou l'heure saisie est invalide (format : jj/mm/aaaa hh:mm).");
            }
            var debut = minutes(debutSpinner);
            var fin = minutes(finSpinner);
            if (!fin.isAfter(debut)) {
                throw new IllegalArgumentException("La fin doit être postérieure au début.");
            }
            var texte = motifField.getText().trim();
            action.accept(new IndisponibiliteCreateRequest(
                    medecin.id(), debut, fin, texte.isEmpty() ? null : texte));
            dispose();
        } catch (RuntimeException exception) {
            // Le formulaire reste ouvert et les saisies sont conservées.
            formError.setText(message(exception));
        }
    }

    // ------------------------- utilitaires -------------------------

    private static void styleSpinner(JSpinner spinner) {
        spinner.setEditor(new JSpinner.DateEditor(spinner, FORMAT));
        ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField().setFont(Theme.fieldFont());
        spinner.setPreferredSize(new Dimension(240, 44));
    }

    private static Date toDate(LocalDateTime value) {
        return Date.from(value.atZone(ZONE).toInstant());
    }

    private static LocalDateTime minutes(JSpinner spinner) {
        return ((Date) spinner.getValue()).toInstant().atZone(ZONE)
                .toLocalDateTime().withSecond(0).withNano(0);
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