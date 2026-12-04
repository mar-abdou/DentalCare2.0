package ma.dentalPro.ui.view.palette.layout;

import java.awt.*;
import javax.swing.*;
import ma.dentalPro.ui.view.palette.Theme;

/** Panneau droit optionnel regroupant les actions du contexte courant. */
public final class ContextSidebar extends JPanel {
    private final JPanel actions = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_SM));

    public ContextSidebar() {
        super(new BorderLayout(0, Theme.SPACE_MD));
        setBackground(Theme.SURFACE);
        setPreferredSize(new java.awt.Dimension(235, 0));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(Theme.SPACE_MD, Theme.SPACE_MD,
                        Theme.SPACE_MD, Theme.SPACE_MD)));
        var title = new JLabel("Actions rapides",
                Theme.symbol(Theme.Symbol.SETTINGS, 19, Theme.PRIMARY), JLabel.LEFT);
        title.setFont(Theme.font(java.awt.Font.BOLD, 17));
        add(title, BorderLayout.NORTH);
        actions.setOpaque(false);
        var holder = new JPanel(new BorderLayout()); holder.setOpaque(false);
        holder.add(actions, BorderLayout.NORTH);
        add(holder, BorderLayout.CENTER);
    }

    public void setActions(JButton... buttons) {
        actions.removeAll();
        for (var button : buttons) {
            button.setHorizontalAlignment(JButton.LEFT);
            actions.add(button);
        }
        revalidate(); repaint();
    }
}
