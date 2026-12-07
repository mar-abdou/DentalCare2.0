package ma.dentalPro.ui.modules.agenda.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import ma.dentalPro.dto.agenda.response.FileAttenteDto;
import ma.dentalPro.dto.agenda.response.MedecinOptionDto;
import ma.dentalPro.dto.agenda.response.RendezVousDto;
import ma.dentalPro.ui.modules.agenda.model.FileAttenteTableModel;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.table.DynamicDataTable;

/** File d'attente du jour : patients arrivés, classés par heure d'arrivée. */
public final class FileAttenteDialog extends JDialog {

    /** Ce que la fenêtre demande à son environnement (le contrôleur, via la fenêtre principale). */
    public interface Actions {
        List<FileAttenteDto> charger(Long idMedecin, LocalDate jour);

        RendezVousDto demarrerConsultation(Long idRdv);
    }

    private static final DateTimeFormatter JOUR_FORMAT =
            DateTimeFormatter.ofPattern("EEEE dd MMMM uuuu", Locale.FRENCH);

    private final MedecinOptionDto medecin;
    private final LocalDate jour;
    private final Actions actions;
    private final FileAttenteTableModel model = new FileAttenteTableModel();
    private final DynamicDataTable dataTable = new DynamicDataTable(model);
    private final JLabel compteur = new JLabel(" ");

    private FileAttenteDialog(Component owner, MedecinOptionDto medecin,
                              LocalDate jour, Actions actions) {
        super(SwingUtilities.getWindowAncestor(owner), "File d'attente",
                ModalityType.APPLICATION_MODAL);
        this.medecin = medecin;
        this.jour = jour;
        this.actions = actions;

        setMinimumSize(new Dimension(820, 520));
        setSize(920, 600);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BACKGROUND);
        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        recharger();
    }

    public static void show(Component owner, MedecinOptionDto medecin,
                            LocalDate jour, Actions actions) {
        new FileAttenteDialog(owner, medecin, jour, actions).setVisible(true);
    }

    // ------------------------- construction -------------------------

    private JPanel buildHeader() {
        var header = new JPanel(new BorderLayout(Theme.SPACE_MD, 0));
        header.setBackground(Theme.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(18, Theme.SPACE_LG, 18, Theme.SPACE_LG)));

        var titles = new JPanel(new java.awt.GridLayout(0, 1));
        titles.setOpaque(false);
        var title = new JLabel("File d'attente — " + medecin.nomComplet(),
                Theme.symbol(Theme.Symbol.PATIENT, 28, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.font(java.awt.Font.BOLD, 26));
        title.setForeground(Theme.TEXT);
        var jourTexte = JOUR_FORMAT.format(jour);
        var subtitle = new JLabel(Character.toUpperCase(jourTexte.charAt(0)) + jourTexte.substring(1));
        subtitle.setFont(Theme.subtitleFont());
        subtitle.setForeground(Theme.TEXT_MUTED);
        titles.add(title);
        titles.add(subtitle);

        compteur.setFont(Theme.font(java.awt.Font.BOLD, 15));
        compteur.setForeground(Theme.PRIMARY);
        header.add(titles, BorderLayout.WEST);
        header.add(compteur, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        var body = new JPanel(new BorderLayout());
        body.setBackground(Theme.BACKGROUND);
        body.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_LG, Theme.SPACE_LG, Theme.SPACE_MD, Theme.SPACE_LG));
        dataTable.setTargetVisibleRows(8);
        body.add(dataTable, BorderLayout.CENTER);
        return body;
    }

    private JPanel buildFooter() {
        var footer = new JPanel(new BorderLayout());
        footer.setBackground(Theme.SURFACE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(12, Theme.SPACE_LG, 12, Theme.SPACE_LG)));

        var left = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        left.setOpaque(false);
        var start = Theme.actionButton("Démarrer la consultation", Theme.Symbol.CONSULTATION, true);
        var refresh = Theme.actionButton("Actualiser", Theme.Symbol.REFRESH, false);
        start.addActionListener(event -> demarrer());
        refresh.addActionListener(event -> recharger());
        left.add(start);
        left.add(refresh);

        var right = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_SM, 0));
        right.setOpaque(false);
        var close = Theme.actionButton("Fermer", Theme.Symbol.CANCEL_ACTION, false);
        close.addActionListener(event -> dispose());
        right.add(close);

        footer.add(left, BorderLayout.WEST);
        footer.add(right, BorderLayout.EAST);
        return footer;
    }

    // ------------------------- comportement -------------------------

    private void demarrer() {
        var item = model.getAt(dataTable.selectedModelRow());
        if (item == null) {
            Alert.warning(this, "Sélectionnez d'abord un patient dans la file d'attente.");
            return;
        }
        try {
            actions.demarrerConsultation(item.idRdv());
            // Le patient passe à EN_COURS : il sort de la file au rechargement.
            recharger();
        } catch (RuntimeException exception) {
            Alert.error(this, message(exception));
        }
    }

    private void recharger() {
        try {
            var file = actions.charger(medecin.id(), jour);
            model.setFile(file);
            compteur.setText(file.isEmpty() ? "Aucun patient en attente"
                    : file.size() + " patient(s) en attente");
        } catch (RuntimeException exception) {
            Alert.error(this, message(exception));
        }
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