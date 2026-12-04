package ma.dentalPro.ui.modules.authentication.view;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.prefs.Preferences;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.fields.CustomPasswordField;
import ma.dentalPro.ui.view.palette.fields.CustomTextField;
import ma.dentalPro.ui.view.palette.fields.PasswordInputPanel;

public class LoginUI extends JFrame {
    private static final String LAST_LOGIN_KEY = "lastSuccessfulLogin";
    private static final String REMEMBER_ME_KEY = "rememberMe";
    private static final Preferences PREFERENCES = Preferences.userNodeForPackage(LoginUI.class);

    private final LoginController controller;
    private JTextField loginField;
    private JPasswordField passwordField;
    private JLabel loginError;
    private JLabel passwordError;
    private JLabel globalError;
    private JButton loginButton;
    private JCheckBox rememberMe;

    public LoginUI(LoginController controller) {
        this.controller = controller;
        Theme.install();

        setTitle("DentalPro — Authentification");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1080, 640);
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
        setResizable(false);
        setContentPane(buildRoot());
        restoreRememberedCredentials();

        installKeyBindings();
        getRootPane().setDefaultButton(loginButton);
        setVisible(false);
    }

    private void loginAction(ActionEvent event) {
        clearErrors();
        controller.onLoginRequested(
                loginField.getText(),
                new String(passwordField.getPassword())
        );
    }

    private void cancelAction(ActionEvent event) {
        controller.onCancelRequested();
    }

    public void showFieldErrors(Map<String, String> errors) {
        if (errors == null || errors.isEmpty()) {
            return;
        }

        loginError.setText(errors.getOrDefault("login", " "));
        passwordError.setText(errors.getOrDefault("password", " "));
        globalError.setText(errors.getOrDefault("_global", " "));
        Theme.showFieldError((CustomTextField) loginField, errors.containsKey("login"));
        Theme.showFieldError((CustomPasswordField) passwordField, errors.containsKey("password"));
    }

    public void clearErrors() {
        loginError.setText(" ");
        passwordError.setText(" ");
        globalError.setText(" ");
        Theme.showFieldError((CustomTextField) loginField, false);
        Theme.showFieldError((CustomPasswordField) passwordField, false);
    }

    public void showGlobalError(String message) {
        globalError.setText(message == null || message.isBlank() ? "Erreur d'authentification" : message);
    }

    /** Mémorise uniquement le login après authentification réussie, jamais le mot de passe. */
    public void rememberSuccessfulLogin(String login) {
        if (login == null || login.isBlank()) return;
        var normalized = login.trim();
        if (rememberMe.isSelected()) {
            PREFERENCES.put(LAST_LOGIN_KEY, normalized);
            PREFERENCES.putBoolean(REMEMBER_ME_KEY, true);
        } else {
            PREFERENCES.remove(LAST_LOGIN_KEY);
            PREFERENCES.putBoolean(REMEMBER_ME_KEY, false);
        }
    }

    private void restoreRememberedCredentials() {
        var remembered = PREFERENCES.getBoolean(REMEMBER_ME_KEY, false);
        rememberMe.setSelected(remembered);
        if (!remembered) return;
        loginField.setText(PREFERENCES.get(LAST_LOGIN_KEY, ""));
    }

    private JPanel buildRoot() {
        var root = new JPanel(new GridLayout(1, 2));
        root.setBackground(Theme.BACKGROUND);
        root.add(buildVisualPanel());
        root.add(buildFormPanel());
        return root;
    }

    private JPanel buildVisualPanel() {
        var panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.PRIMARY);
        var image = new JLabel(Theme.loginHero(465, 640));
        image.setHorizontalAlignment(SwingConstants.CENTER);
        panel.add(image, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildFormPanel() {
        var outer = new JPanel(new BorderLayout());
        outer.setBackground(Theme.BACKGROUND);
        outer.setBorder(new EmptyBorder(34, 34, 34, 34));

        var card = new JPanel();
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        var brand = new JLabel("DENTALPRO");
        brand.setFont(Theme.font(java.awt.Font.BOLD, 15));
        brand.setForeground(Theme.ACCENT);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);

        var title = new JLabel("Bienvenue");
        title.setFont(Theme.titleFont());
        title.setForeground(Theme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        var subtitle = new JLabel("Connectez-vous à votre espace de gestion");
        subtitle.setFont(Theme.subtitleFont());
        subtitle.setForeground(Theme.TEXT_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(brand);
        card.add(Box.createVerticalStrut(Theme.SPACE_SM));
        card.add(title);
        card.add(Box.createVerticalStrut(Theme.SPACE_XS));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(Theme.SPACE_LG));
        card.add(buildLoginRow());
        card.add(loginError);
        card.add(Box.createVerticalStrut(Theme.SPACE_SM));
        card.add(buildPasswordRow());
        card.add(passwordError);
        rememberMe = new JCheckBox("Se souvenir de mon identifiant");
        rememberMe.setOpaque(false);
        rememberMe.setFont(Theme.font(java.awt.Font.PLAIN, 13));
        rememberMe.setForeground(Theme.TEXT_MUTED);
        rememberMe.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(Box.createVerticalStrut(Theme.SPACE_XS));
        card.add(rememberMe);

        globalError = createErrorLabel(SwingConstants.CENTER);
        globalError.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(Box.createVerticalStrut(Theme.SPACE_SM));
        card.add(globalError);
        card.add(Box.createVerticalGlue());
        card.add(buildButtons());

        outer.add(card, BorderLayout.CENTER);
        return outer;
    }

    private JPanel buildLoginRow() {
        var row = createFieldRow();
        var icon = new JLabel(Theme.icon(Theme.Icon.USER, 38));
        icon.setBorder(new EmptyBorder(0, 0, 0, Theme.SPACE_SM));

        var field = new CustomTextField("Nom d'utilisateur");
        Theme.style(field);
        loginField = field;
        loginError = createErrorLabel(SwingConstants.LEFT);

        row.add(icon);
        row.add(field);
        return row;
    }

    private JPanel buildPasswordRow() {
        var row = createFieldRow();
        var icon = new JLabel(Theme.icon(Theme.Icon.LOCK, 38));
        icon.setBorder(new EmptyBorder(0, 0, 0, Theme.SPACE_SM));

        var passwordInput = new PasswordInputPanel("Mot de passe");
        passwordField = passwordInput.getField();
        passwordError = createErrorLabel(SwingConstants.LEFT);

        row.add(icon);
        row.add(passwordInput);
        return row;
    }

    private JPanel createFieldRow() {
        var row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        return row;
    }

    private JLabel createErrorLabel(int alignment) {
        var label = new JLabel(" ", alignment);
        label.setFont(Theme.errorFont());
        label.setForeground(Theme.ERROR);
        label.setBorder(new EmptyBorder(Theme.SPACE_XS, 50, 0, 0));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JPanel buildButtons() {
        loginButton = Theme.primaryButton("Se connecter", Theme.Icon.SIGN_IN);
        loginButton.addActionListener(this::loginAction);

        var cancelButton = Theme.secondaryButton("Annuler", Theme.Icon.CANCEL);
        cancelButton.addActionListener(this::cancelAction);

        var panel = new JPanel(new FlowLayout(FlowLayout.CENTER, Theme.SPACE_SM, 0));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_MD, 0, 0, 0));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(loginButton);
        panel.add(cancelButton);
        return panel;
    }

    private void installKeyBindings() {
        InputMap inputMap = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = getRootPane().getActionMap();
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "CANCEL");
        actionMap.put("CANCEL", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                cancelAction(event);
            }
        });
    }
}
