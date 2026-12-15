package ma.dentalPro.ui.modules.administration;

import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.administration.AccountStatistics;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.security.administration.AdministrationService;
import ma.dentalPro.ui.modules.administration.AdministrationController.Page;
import ma.dentalPro.ui.view.palette.Theme;

final class DashboardPanel extends JPanel {
    private final Consumer<Page> navigate;

    DashboardPanel(UserPrincipal user, AccountStatistics data, Page page, Consumer<Page> navigate) {
        super(new BorderLayout());
        this.navigate = navigate;
        boolean home = page == Page.HOME;
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(32, 34, 28, 34));
        var top = transparent(new BorderLayout(0, 28));
        var heading = transparent(new BorderLayout(14, 0));
        var intro = transparent(new BorderLayout(0, 8));
        intro.add(label(home ? "Bienvenue, " + user.nom() : "Utilisateurs", 32, Theme.TEXT), BorderLayout.NORTH);
        var subtitle = new JLabel(home ? "Vue d’ensemble des comptes du cabinet"
                : "Consultation des effectifs par rôle. La gestion des comptes est à venir.");
        subtitle.setFont(Theme.subtitleFont());
        subtitle.setForeground(Theme.TEXT_MUTED);
        intro.add(subtitle);
        heading.add(intro);
        var refresh = Theme.actionButton("Actualiser", Theme.Symbol.REFRESH, false);
        refresh.addActionListener(event -> navigate.accept(page));
        var tools = transparent(new FlowLayout(FlowLayout.RIGHT, 0, 8));
        tools.add(refresh);
        heading.add(tools, BorderLayout.EAST);
        top.add(heading, BorderLayout.NORTH);
        var metrics = transparent(new GridLayout(1, 3, 18, 0));
        metrics.add(metric("Total des comptes", data.total(), Theme.Symbol.SEX, Theme.PRIMARY));
        metrics.add(metric("Comptes actifs", data.active(), Theme.Symbol.INSURANCE, new Color(0, 126, 117)));
        metrics.add(metric("Comptes désactivés", data.disabled(), Theme.Symbol.PASSWORD, new Color(164, 92, 18)));
        top.add(metrics, BorderLayout.CENTER);
        var detail = transparent(new BorderLayout(18, 0));
        detail.add(roles(data, home));
        if (home) detail.add(shortcuts(user), BorderLayout.EAST);
        top.add(detail, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
    }

    private JPanel metric(String title, long count, Theme.Symbol icon, Color color) {
        var box = card(new BorderLayout(12, 12));
        box.add(label(title, 15, Theme.TEXT_MUTED), BorderLayout.NORTH);
        box.add(label(Long.toString(count), 40, color));
        box.add(new JLabel(Theme.symbol(icon, 34, color)), BorderLayout.EAST);
        return box;
    }

    private JPanel roles(AccountStatistics data, boolean home) {
        var box = card(new BorderLayout(0, 22));
        box.add(label("Répartition par rôle", 21, Theme.TEXT), BorderLayout.NORTH);
        var list = transparent(new GridLayout(0, 1, 0, 18));
        for (var role : data.roles()) {
            var row = transparent(new BorderLayout(10, 9));
            row.add(label(roleTitle(role.role()), 15, Theme.TEXT), BorderLayout.WEST);
            String count = Long.toString(role.total());
            if (!home) count = "Total : " + count + "   ·   Actifs : " + (role.total() - role.disabled())
                    + "   ·   Désactivés : " + role.disabled();
            row.add(label(count, 15, Theme.PRIMARY), BorderLayout.EAST);
            var bar = new JProgressBar(0, 1000);
            bar.setBorderPainted(false);
            bar.setBackground(Theme.BACKGROUND);
            bar.setForeground(Theme.ACCENT);
            bar.setValue(data.total() == 0 ? 0 : (int) (role.total() * 1000 / data.total()));
            bar.setPreferredSize(new Dimension(160, 8));
            row.add(bar, BorderLayout.SOUTH);
            list.add(row);
        }
        if (data.roles().isEmpty()) list.add(new JLabel("Aucun rôle défini."));
        box.add(list);
        var note = new JLabel("Un compte peut avoir plusieurs rôles.");
        note.setFont(Theme.font(Font.PLAIN, 13));
        note.setForeground(Theme.TEXT_MUTED);
        box.add(note, BorderLayout.SOUTH);
        return box;
    }

    private JPanel shortcuts(UserPrincipal user) {
        var box = card(new BorderLayout(0, 16));
        box.add(label("Accès rapides", 21, Theme.TEXT), BorderLayout.NORTH);
        var actions = transparent(new GridLayout(0, 1, 0, 10));
        actions.add(shortcut(Page.USERS, "Voir les effectifs"));
        actions.add(shortcut(Page.ROLES, "Mes permissions"));
        if (user.privileges().contains(AdministrationService.PROFILE)) {
            actions.add(shortcut(Page.PROFILE, "Mon profil"));
        }
        box.add(actions);
        return box;
    }

    private JButton shortcut(Page page, String title) {
        var button = Theme.actionButton(title, page.icon, false);
        button.setHorizontalAlignment(JButton.LEFT);
        button.addActionListener(event -> navigate.accept(page));
        return button;
    }

    private static String roleTitle(RoleType type) {
        return switch (type) {
            case ADMIN -> "Administrateurs";
            case MEDECIN -> "Médecins";
            case SECRETAIRE -> "Secrétaires";
        };
    }

    private static JPanel card(LayoutManager layout) {
        var panel = new JPanel(layout);
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(22, 22, 22, 22)));
        return panel;
    }

    private static JPanel transparent(LayoutManager layout) {
        var panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private static JLabel label(String text, int size, Color color) {
        var label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, size));
        label.setForeground(color);
        return label;
    }
}
