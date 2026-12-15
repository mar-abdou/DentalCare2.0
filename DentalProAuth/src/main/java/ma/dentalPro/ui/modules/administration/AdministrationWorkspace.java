package ma.dentalPro.ui.modules.administration;

import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.EnumMap;
import java.util.function.Consumer;
import javax.swing.*;
import ma.dentalPro.dto.security.administration.AccountStatistics;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.security.administration.AdministrationService;
import ma.dentalPro.ui.modules.administration.AdministrationController.Page;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.layout.AppHeader;

final class AdministrationWorkspace extends JFrame {
    private final Consumer<Page> navigate;
    private final Runnable logout;
    private final EnumMap<Page, JButton> menu = new EnumMap<>(Page.class);
    private final JPanel content = new JPanel(new BorderLayout());
    private final JPanel header = new JPanel(new BorderLayout());
    private final JLabel status = new JLabel(" ");
    private UserPrincipal user;

    AdministrationWorkspace(UserPrincipal user, Consumer<Page> navigate, Runnable logout) {
        super("DentalPro — Administration");
        this.user = user;
        this.navigate = navigate;
        this.logout = logout;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) { logout.run(); }
        });
        add(header, BorderLayout.NORTH);
        add(sidebar(), BorderLayout.WEST);
        content.setBackground(Theme.BACKGROUND);
        add(content, BorderLayout.CENTER);
        status.setBorder(BorderFactory.createEmptyBorder(6, 20, 6, 20));
        status.setFont(Theme.font(Font.PLAIN, 14));
        add(status, BorderLayout.SOUTH);
        updateIdentity(user);
        setMinimumSize(new Dimension(1000, 660));
        var bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1380, bounds.width), Math.min(860, bounds.height));
        setLocationRelativeTo(null);
    }

    void updateIdentity(UserPrincipal current) {
        user = current;
        header.removeAll();
        boolean canOpenProfile = user.privileges().contains(AdministrationService.PROFILE);
        header.add(new AppHeader(user, canOpenProfile ? action -> {
            if ("LOGOUT".equals(action)) logout.run();
            else if ("PROFILE".equals(action)) navigate.accept(Page.PROFILE);
        } : null, true, false));
        header.revalidate();
        header.repaint();
    }

    private JPanel sidebar() {
        var sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.SIDEBAR);
        sidebar.setBorder(BorderFactory.createEmptyBorder(28, 14, 20, 14));
        var caption = new JLabel("   ADMINISTRATION");
        caption.setFont(Theme.font(Font.BOLD, 13));
        caption.setForeground(Theme.SIDEBAR_TEXT_MUTED);
        sidebar.add(caption, BorderLayout.NORTH);
        var buttons = new JPanel(new GridLayout(0, 1, 0, 6));
        buttons.setOpaque(false);
        buttons.setBorder(BorderFactory.createEmptyBorder(22, 0, 0, 0));
        for (var page : Page.values()) {
            if (page == Page.PROFILE && !user.privileges().contains(AdministrationService.PROFILE)) continue;
            var button = item(page.title, page.icon, () -> navigate.accept(page));
            menu.put(page, button);
            buttons.add(button);
        }
        var holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(buttons, BorderLayout.NORTH);
        sidebar.add(holder, BorderLayout.CENTER);
        sidebar.add(item("Déconnexion", Theme.Symbol.LOGOUT, logout), BorderLayout.SOUTH);
        return sidebar;
    }

    private JButton item(String title, Theme.Symbol icon, Runnable action) {
        var button = new JButton(title, Theme.symbol(icon, 19, Color.WHITE));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setIconTextGap(12);
        button.setFont(Theme.font(Font.BOLD, 15));
        button.setForeground(Color.WHITE);
        button.setBackground(Theme.SIDEBAR);
        button.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 19));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(event -> action.run());
        return button;
    }

    void showAccounts(Page page, AccountStatistics data) {
        showPage(page, new DashboardPanel(user, data, page, navigate));
    }

    void showProfile(JPanel panel) {
        showPage(Page.PROFILE, panel);
    }

    void showSection(Page page, UserPrincipal current) {
        var panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(36, 36, 36, 36));
        panel.setBackground(Theme.BACKGROUND);
        var title = new JLabel(page.title);
        title.setFont(Theme.titleFont());
        panel.add(title);
        panel.add(Box.createVerticalStrut(24));
        var card = new JPanel();
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(Theme.cardBorder());
        card.setBackground(Theme.SURFACE);
        if (page == Page.ROLES) {
            var subtitle = new JLabel("Droits de votre session administrateur");
            subtitle.setFont(Theme.font(Font.BOLD, 19));
            card.add(subtitle);
            for (String code : current.privileges()) {
                String label = switch (code) {
                    case AdministrationService.DASHBOARD -> "Consulter les statistiques des comptes";
                    case AdministrationService.PROFILE -> "Gérer mon profil et mon mot de passe";
                    case "AUTH_SESSION_MANAGE" -> "Me connecter et me déconnecter";
                    default -> null;
                };
                if (label != null) {
                    card.add(Box.createVerticalStrut(20));
                    var permission = new JLabel(label, Theme.symbol(Theme.Symbol.INSURANCE, 21, Theme.SUCCESS), JLabel.LEFT);
                    permission.setIconTextGap(12);
                    card.add(permission);
                }
            }
            card.add(Box.createVerticalStrut(28));
        }
        var planned = new JLabel(page == Page.ROLES ? "Attribution des rôles et des permissions à venir."
                : "La configuration du cabinet sera disponible dans une prochaine version.");
        planned.setForeground(Theme.TEXT_MUTED);
        card.add(planned);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
        panel.add(card);
        showPage(page, panel);
    }

    private void showPage(Page page, JPanel panel) {
        menu.forEach((key, button) -> button.setBackground(key == page ? Theme.ACCENT : Theme.SIDEBAR));
        content.removeAll();
        if (page == Page.PROFILE) {
            content.add(panel); // Le profil possède déjà sa propre zone de défilement.
        } else {
            var scroll = new JScrollPane(panel);
            scroll.setBorder(null);
            scroll.getVerticalScrollBar().setUnitIncrement(18);
            content.add(scroll);
        }
        content.revalidate();
        content.repaint();
    }

    void status(String message) {
        status.setForeground(Theme.TEXT_MUTED);
        status.setText(message.isBlank() ? "Session ouverte le " + Theme.formatDateTime(user.sessionStartedAt()) : message);
    }

    void error(String message) {
        status.setForeground(Theme.ERROR);
        status.setText(message);
    }
}
