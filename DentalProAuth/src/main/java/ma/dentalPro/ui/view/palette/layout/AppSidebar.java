package ma.dentalPro.ui.view.palette.layout;

import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.*;
import ma.dentalPro.ui.view.palette.Theme;

/** Navigation principale commune aux modules de l'application. */
public final class AppSidebar extends JPanel {

    private final Map<String, JButton> buttons = new LinkedHashMap<>();
    private final Map<String, Theme.Symbol> icons = new LinkedHashMap<>();

    public AppSidebar(Consumer<String> navigation) {
        super(new BorderLayout());
        setBackground(Theme.SIDEBAR);
        setPreferredSize(new java.awt.Dimension(210, 0));
        setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_MD, Theme.SPACE_SM,
                Theme.SPACE_MD, Theme.SPACE_SM));
        var caption = new JLabel("  Navigation");
        caption.setFont(Theme.font(java.awt.Font.BOLD, 12));
        caption.setForeground(Theme.SIDEBAR_TEXT_MUTED);
        add(caption, BorderLayout.NORTH);

        var menu = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_SM));
        menu.setOpaque(false);
        menu.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_MD, 0, 0, 0));
        addItem(menu, "PATIENTS", "Patients", Theme.Symbol.PATIENT, navigation);
        addItem(menu, "AGENDA", "Agenda", Theme.Symbol.CALENDAR, navigation);
        var holder = new JPanel(new BorderLayout());
        holder.setOpaque(false); holder.add(menu, BorderLayout.NORTH);
        add(holder, BorderLayout.CENTER);
        select("PATIENTS");
    }

    public void select(String page) {
        buttons.forEach((name, button) -> {
            var active = name.equals(page);
            button.setBackground(active ? Theme.ACCENT : Theme.SIDEBAR);
            button.setForeground(Theme.SIDEBAR_TEXT);
            // Chaque bouton garde sa propre icône.
            button.setIcon(Theme.symbol(icons.getOrDefault(name, Theme.Symbol.PATIENT),
                    20, Theme.SIDEBAR_TEXT));
        });
    }

    private void addItem(JPanel menu, String id, String label, Theme.Symbol icon,
                         Consumer<String> navigation) {
        var button = new JButton(label, Theme.symbol(icon, 20, Theme.SIDEBAR_TEXT));
        button.setHorizontalAlignment(JButton.LEFT);
        button.setIconTextGap(Theme.SPACE_SM);
        button.setFont(Theme.font(java.awt.Font.BOLD, 15));
        button.setForeground(Theme.SIDEBAR_TEXT);
        button.setBackground(Theme.SIDEBAR);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(13, 15, 13, 15));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent event) {
                if (!button.getBackground().equals(Theme.ACCENT)) button.setBackground(Theme.SIDEBAR_HOVER);
            }
            @Override public void mouseExited(java.awt.event.MouseEvent event) {
                if (!button.getBackground().equals(Theme.ACCENT)) button.setBackground(Theme.SIDEBAR);
            }
        });
        button.addActionListener(event -> { select(id); navigation.accept(id); });
        icons.put(id, icon);
        buttons.put(id, button);
        menu.add(button);
    }
}