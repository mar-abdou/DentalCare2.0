package ma.dentalPro.ui.view.palette.layout;

import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.*;
import ma.dentalPro.ui.view.palette.Theme;

/** Pied de page commun : état technique, version et horloge de travail. */
public final class AppFooter extends JPanel {
    private final JLabel clock = new JLabel();

    public AppFooter() {
        super(new BorderLayout());
        setBackground(Theme.SURFACE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(7, Theme.SPACE_MD, 7, Theme.SPACE_MD)));
        var status = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        status.setOpaque(false);
        var connected = new JLabel("Base de données opérationnelle",
                Theme.symbol(Theme.Symbol.DATABASE, 13, Theme.SUCCESS), JLabel.LEFT);
        connected.setForeground(Theme.TEXT_MUTED);
        connected.setFont(Theme.font(java.awt.Font.PLAIN, 12));
        status.add(connected);
        status.add(new JLabel("•  DentalPro 1.0  •  Environnement sécurisé"));
        add(status, BorderLayout.WEST);
        clock.setIcon(Theme.symbol(Theme.Symbol.CLOCK, 14, Theme.PRIMARY));
        clock.setFont(Theme.font(java.awt.Font.PLAIN, 12));
        add(clock, BorderLayout.EAST);
        updateClock();
        new Timer(30_000, event -> updateClock()).start();
    }

    private void updateClock() {
        clock.setText("  " + LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("dd/MM/yyyy  HH:mm")));
    }
}
