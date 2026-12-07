package ma.dentalPro.ui.modules.agenda.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import ma.dentalPro.dto.agenda.request.IndisponibiliteCreateRequest;
import ma.dentalPro.dto.agenda.response.IndisponibiliteDto;
import ma.dentalPro.dto.agenda.response.IndisponibiliteResultDto;
import ma.dentalPro.dto.agenda.response.MedecinOptionDto;
import ma.dentalPro.ui.modules.agenda.model.IndisponibiliteTableModel;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.table.DynamicDataTable;

/** Liste des indisponibilités d'un médecin, avec ajout et suppression. */
public final class IndisponibilitesDialog extends JDialog {

    /** Ce que la fenêtre demande à son environnement (le contrôleur, via la fenêtre principale). */
    public interface Actions {
        List<IndisponibiliteDto> lister(Long idMedecin);

        IndisponibiliteResultDto declarer(IndisponibiliteCreateRequest request);

        boolean supprimer(Long idIndisponibilite);
    }

    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final MedecinOptionDto medecin;
    private final LocalDate jour;
    private final Actions actions;
    private final IndisponibiliteTableModel model = new IndisponibiliteTableModel();
    private final DynamicDataTable dataTable = new DynamicDataTable(model);
    private final JLabel compteur = new JLabel(" ");

    private IndisponibilitesDialog(Component owner, MedecinOptionDto medecin,
                                   LocalDate jour, Actions actions) {
        super(SwingUtilities.getWindowAncestor(owner), "Indisponibilités",
                ModalityType.APPLICATION_MODAL);
        this.medecin = medecin;
        this.jour = jour;
        this.actions = actions;

        setMinimumSize(new Dimension(820, 540));
        setSize(920, 620);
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
        new IndisponibilitesDialog(owner, medecin, jour, actions).setVisible(true);
    }

    // ------------------------- construction -------------------------

    private JPanel buildHeader() {
        var header = new JPanel(new BorderLayout(Theme.SPACE_MD, 0));
        header.setBackground(Theme.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(18, Theme.SPACE_LG, 18, Theme.SPACE_LG)));
        var title = new JLabel("Indisponibilités — " + medecin.nomComplet(),
                Theme.symbol(Theme.Symbol.CLOCK, 28, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.font(java.awt.Font.BOLD, 26));
        title.setForeground(Theme.TEXT);
        compteur.setFont(Theme.font(java.awt.Font.PLAIN, 14));
        compteur.setForeground(Theme.TEXT_MUTED);
        header.add(title, BorderLayout.WEST);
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
        var add = Theme.actionButton("Ajouter", Theme.Symbol.ADD, true);
        var delete = Theme.actionButton("Supprimer", Theme.Symbol.DELETE, false);
        add.addActionListener(event -> ajouter());
        delete.addActionListener(event -> supprimer());
        left.add(add);
        left.add(delete);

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

    private void ajouter() {
        IndisponibiliteFormDialog.show(this, medecin, jour, request -> {
            // Si le service refuse, l'exception remonte au formulaire qui reste ouvert.
            var resultat = actions.declarer(request);
            recharger();
            signaler(resultat);
        });
    }

    /** Annonce l'enregistrement et liste les rendez-vous à déplacer (CA-16). */
    private void signaler(IndisponibiliteResultDto resultat) {
        var impactes = resultat.rdvAReplanifier();
        if (impactes.isEmpty()) {
            Alert.success(this, "Indisponibilité enregistrée.");
            return;
        }
        var message = new StringBuilder("Indisponibilité enregistrée.\n\n")
                .append(impactes.size())
                .append(" rendez-vous existant(s) tombent dans cette plage et doivent être déplacés :\n");
        for (var rdv : impactes) {
            message.append("\n• ").append(DATE_HEURE.format(rdv.debut()))
                    .append("  ").append(rdv.patientNomComplet());
        }
        Alert.warning(this, message.toString());
    }

    private void supprimer() {
        var item = model.getIndisponibiliteAt(dataTable.selectedModelRow());
        if (item == null) {
            Alert.warning(this, "Sélectionnez d'abord une indisponibilité dans le tableau.");
            return;
        }
        if (!Alert.confirm(this, "Supprimer cette indisponibilité ?")) return;
        try {
            actions.supprimer(item.id());
            recharger();
        } catch (RuntimeException exception) {
            Alert.error(this, message(exception));
        }
    }

    private void recharger() {
        try {
            var liste = actions.lister(medecin.id());
            model.setIndisponibilites(liste);
            compteur.setText(liste.size() + " indisponibilité(s)");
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