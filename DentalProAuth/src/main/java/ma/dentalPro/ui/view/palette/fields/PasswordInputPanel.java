package ma.dentalPro.ui.view.palette.fields;

import java.awt.*;
import javax.swing.*;
import ma.dentalPro.ui.view.palette.Theme;

/** Champ mot de passe thématisé avec commande afficher/masquer intégrée. */
public final class PasswordInputPanel extends JPanel {
    private final CustomPasswordField field;
    private final JToggleButton visible;

    public PasswordInputPanel(String hint) {
        setLayout(null);
        setOpaque(false);
        setPreferredSize(new Dimension(360, Theme.FIELD_HEIGHT));
        setMinimumSize(new Dimension(240, Theme.FIELD_HEIGHT));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.FIELD_HEIGHT));

        field = new CustomPasswordField(hint);
        Theme.style(field);
        // Réserve une zone exclusive au bouton afficher/masquer.
        field.setBorder(javax.swing.BorderFactory.createEmptyBorder(5, 16, 5, 58));
        field.setHorizontalAlignment(CustomPasswordField.LEFT);
        field.setAlignmentX(0.5f);
        field.setAlignmentY(0.5f);

        visible = new JToggleButton(Theme.symbol(Theme.Symbol.DETAILS, 17, Theme.TEXT_MUTED));
        visible.setToolTipText("Afficher ou masquer le mot de passe");
        visible.setPreferredSize(new Dimension(42, 42));
        visible.setMinimumSize(new Dimension(42, 42));
        visible.setMaximumSize(new Dimension(42, 42));
        visible.setAlignmentX(0.98f);
        visible.setAlignmentY(0.5f);
        visible.setOpaque(false);
        visible.setContentAreaFilled(false);
        visible.setBorderPainted(false);
        visible.setFocusPainted(false);
        visible.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        var defaultEcho = field.getEchoChar();
        visible.addActionListener(event -> {
            var show = visible.isSelected();
            field.setEchoChar(show ? (char) 0 : defaultEcho);
            visible.setToolTipText(show ? "Masquer le mot de passe" : "Afficher le mot de passe");
        });

        // Le bouton est ajouté en premier afin de rester au-dessus du champ.
        add(visible);
        add(field);
        setComponentZOrder(visible, 0);
    }

    @Override public void doLayout() {
        int width = getWidth();
        int height = getHeight();
        field.setBounds(0, 0, width, height);
        var eye = getComponent(0);
        int buttonSize = 42;
        eye.setBounds(Math.max(0, width - buttonSize - 8),
                Math.max(0, (height - buttonSize) / 2), buttonSize, buttonSize);
    }

    public char[] getPassword() { return field.getPassword(); }
    public CustomPasswordField getField() { return field; }

    public void clearPassword() {
        field.setText("");
        if (visible.isSelected()) {
            visible.doClick(0);
        }
    }
}
