package ma.dentalPro.ui.modules.authentication.view;

import java.awt.*;
import java.util.function.Consumer;
import ma.dentalPro.ui.modules.authentication.controller.impl.BackgroundTask;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.service.security.authorization.AccessDeniedException;
import javax.swing.*;
import ma.dentalPro.dto.security.authentication.PasswordChangeRequest;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.fields.PasswordInputPanel;

/** Fenêtre dédiée et sécurisée au changement du mot de passe courant. */
public final class PasswordChangeDialog extends JDialog {
    private final PasswordInputPanel oldPassword = new PasswordInputPanel("Ancien mot de passe");
    private final PasswordInputPanel newPassword = new PasswordInputPanel("Nouveau mot de passe");
    private final PasswordInputPanel confirmation = new PasswordInputPanel("Confirmer le nouveau mot de passe");
    private final JLabel error = new JLabel(" ");

    private PasswordChangeDialog(Component owner, Consumer<PasswordChangeRequest> change, Runnable denied) {
        super(owner instanceof Window window ? window : SwingUtilities.getWindowAncestor(owner), "Changer le mot de passe",
                ModalityType.APPLICATION_MODAL);
        setMinimumSize(new Dimension(560, 480));
        setSize(620, 520);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        add(header(), BorderLayout.NORTH);
        add(form(), BorderLayout.CENTER);
        add(footer(change, denied), BorderLayout.SOUTH);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    }

    public static void show(Component owner, AuthService service) {
        new PasswordChangeDialog(owner, service::changePassword, () -> {}).setVisible(true);
    }

    public static void show(Component owner, Consumer<PasswordChangeRequest> change, Runnable denied) {
        new PasswordChangeDialog(owner, change, denied).setVisible(true);
    }

    private JPanel header() {
        var panel = new JPanel(new BorderLayout(Theme.SPACE_MD, 0));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(18, Theme.SPACE_LG, 18, Theme.SPACE_LG)));
        var title = new JLabel("Sécurité du compte",
                Theme.symbol(Theme.Symbol.PASSWORD, 27, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.font(java.awt.Font.BOLD, 25));
        panel.add(title, BorderLayout.CENTER);
        return panel;
    }

    private JPanel form() {
        var panel = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_SM));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(Theme.cardBorder());
        panel.add(caption("Mot de passe actuel")); panel.add(oldPassword);
        panel.add(caption("Nouveau mot de passe")); panel.add(newPassword);
        panel.add(caption("Confirmation")); panel.add(confirmation);
        error.setForeground(Theme.ERROR); error.setFont(Theme.errorFont()); panel.add(error);
        return panel;
    }

    private JPanel footer(Consumer<PasswordChangeRequest> change, Runnable denied) {
        var panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_SM, 0));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(BorderFactory.createEmptyBorder(12, Theme.SPACE_LG, 12, Theme.SPACE_LG));
        var cancel = Theme.actionButton("Annuler", Theme.Symbol.CANCEL_ACTION, false);
        var save = Theme.actionButton("Modifier le mot de passe", Theme.Symbol.SAVE, true);
        cancel.addActionListener(event -> dispose());
        save.addActionListener(event -> {
            var request = new PasswordChangeRequest(new String(oldPassword.getPassword()),
                    new String(newPassword.getPassword()), new String(confirmation.getPassword()));
            save.setEnabled(false);
            cancel.setEnabled(false);
            setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
            BackgroundTask.run(() -> {
                change.accept(request);
                return null;
            }, ignored -> {
                if (!isDisplayable()) return;
                dispose();
                Alert.success(getOwner(), "Mot de passe modifié avec succès.");
            }, failure -> {
                if (!isDisplayable()) return;
                if (failure instanceof AccessDeniedException) {
                    dispose();
                    denied.run();
                    return;
                }
                setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                save.setEnabled(true);
                cancel.setEnabled(true);
                error.setText(failure instanceof ServiceException ? failure.getMessage()
                        : "Modification impossible. Veuillez réessayer.");
            });
        });
        panel.add(cancel); panel.add(save); return panel;
    }


    private JLabel caption(String text) {
        var label = new JLabel(text);
        label.setFont(Theme.font(java.awt.Font.BOLD, 13));
        label.setForeground(Theme.TEXT); return label;
    }
}
