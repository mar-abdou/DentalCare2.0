package ma.dentalPro.ui.modules.authentication.view;

import java.awt.*;
import javax.swing.*;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.fields.CustomTextField;
import ma.dentalPro.ui.view.palette.fields.PasswordInputPanel;

public final class PasswordRecoveryDialog extends JDialog {
    public enum Step { EMAIL, CODE, PASSWORD }
    private Step step = Step.EMAIL;
    private final JLabel heading = new JLabel();
    private final JTextArea message = new JTextArea(3, 34);
    private final CardLayout pages = new CardLayout();
    private final JPanel fields = new JPanel(pages);
    private final CustomTextField email = new CustomTextField("Adresse e-mail");
    private final PasswordInputPanel code = new PasswordInputPanel("Code reçu par e-mail");
    private final PasswordInputPanel password = new PasswordInputPanel("Nouveau mot de passe");
    private final PasswordInputPanel confirmation = new PasswordInputPanel("Confirmer le mot de passe");
    private final JButton next = Theme.actionButton("Continuer", Theme.Symbol.SAVE, true);
    private final JButton cancel = Theme.actionButton("Annuler", Theme.Symbol.CANCEL_ACTION, false);

    public PasswordRecoveryDialog(JFrame owner) {
        super(owner, "Récupération du mot de passe", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        var body = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        body.setBackground(Theme.SURFACE);
        body.setBorder(Theme.cardBorder());
        heading.setFont(Theme.titleFont());
        heading.setForeground(Theme.PRIMARY);
        body.add(heading, BorderLayout.NORTH);
        Theme.style(email);
        fields.setOpaque(false);
        fields.add(form("Adresse e-mail enregistrée", email), Step.EMAIL.name());
        fields.add(form("Code de vérification", code), Step.CODE.name());
        var newPasswordForm = new JPanel(new GridLayout(2, 1, 0, Theme.SPACE_SM));
        newPasswordForm.setOpaque(false);
        newPasswordForm.add(form("Nouveau mot de passe", password));
        newPasswordForm.add(form("Confirmation", confirmation));
        fields.add(newPasswordForm, Step.PASSWORD.name());
        body.add(fields, BorderLayout.CENTER);

        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setOpaque(false);
        message.setEditable(false);
        message.setFocusable(false);
        message.setFont(Theme.subtitleFont());
        var footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(message, BorderLayout.CENTER);
        var buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(next);
        footer.add(buttons, BorderLayout.SOUTH);
        body.add(footer, BorderLayout.SOUTH);
        setContentPane(body);
        cancel.addActionListener(event -> dispose());
        getRootPane().setDefaultButton(next);
        showStep(Step.EMAIL);
        pack();
        setMinimumSize(new Dimension(Math.max(520, getWidth()), getHeight()));
        setLocationRelativeTo(owner);
    }

    private JPanel form(String label, JComponent field) {
        var panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        var caption = new JLabel(label);
        caption.setLabelFor(field);
        panel.add(caption, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    public void showStep(Step value) {
        step = value;
        pages.show(fields, step.name());
        switch (step) {
            case EMAIL -> {
                heading.setText("Retrouver mon compte");
                info("Saisissez l’adresse e-mail associée à votre compte DentalPro.");
                next.setText("Demander un code");
            }
            case CODE -> {
                heading.setText("Vérifier le code");
                info("Si un compte actif correspond à cette adresse, vous recevrez un code valable 10 minutes. Vérifiez aussi les courriers indésirables.");
                next.setText("Vérifier");
                code.getField().requestFocusInWindow();
            }
            case PASSWORD -> {
                heading.setText("Choisir un mot de passe");
                code.clearPassword();
                info("Au moins 8 caractères, dont une majuscule, une minuscule, un chiffre et un caractère spécial.");
                next.setText("Réinitialiser");
                password.getField().requestFocusInWindow();
            }
        }
    }

    public void busy(boolean busy) {
        next.setEnabled(!busy);
        boolean committing = busy && step == Step.PASSWORD;
        cancel.setEnabled(!committing);
        setDefaultCloseOperation(committing ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
    }

    public void error(String text) {
        message.setForeground(Theme.ERROR);
        message.setText(text);
    }

    private void info(String text) {
        message.setForeground(Theme.TEXT);
        message.setText(text);
    }

    public Step step() { return step; }
    public String email() { return email.getText(); }
    public String code() { return new String(code.getPassword()); }
    public String password() { return new String(password.getPassword()); }
    public String confirmation() { return new String(confirmation.getPassword()); }
    public void onContinue(Runnable action) { next.addActionListener(event -> action.run()); }

    @Override public void dispose() {
        code.clearPassword();
        password.clearPassword();
        confirmation.clearPassword();
        super.dispose();
    }
}
