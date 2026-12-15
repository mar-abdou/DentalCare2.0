package ma.dentalPro.ui.modules.authentication.view;

import java.awt.*;
import java.time.LocalDate;
import java.util.StringJoiner;
import java.util.function.Consumer;
import javax.swing.*;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.UserProfileDto;
import ma.dentalPro.dto.security.authentication.UserProfileUpdateRequest;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.fields.CustomDateField;
import ma.dentalPro.ui.view.palette.fields.CustomTextField;

/** Profil personnel complet et informations de la session connectée. */
public final class CurrentUserProfilePanel extends JPanel {
    private final Consumer<UserProfileUpdateRequest> saveAction;
    private final Runnable passwordAction;
    private final CustomTextField nom = field("Nom");
    private final CustomTextField prenom = field("Prénom");
    private final CustomTextField email = field("Email");
    private final CustomTextField telephone = field("Téléphone");
    private final CustomTextField cin = field("CIN");
    private final CustomTextField adresse = field("Adresse");
    private final CustomDateField naissance = birthDateField();
    private UserProfileDto profile;
    private final JPanel editActions = new JPanel(new FlowLayout(FlowLayout.RIGHT));

    public CurrentUserProfilePanel(AuthService service, Runnable profileChanged) {
        super(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        this.saveAction = request -> {
            profile = service.updateCurrentProfile(request);
            setEditable(false);
            profileChanged.run();
            Alert.success(this, "Profil mis à jour avec succès.");
        };
        this.passwordAction = () -> PasswordChangeDialog.show(this, service);
        this.profile = service.getCurrentProfile();
        build();
    }

    public CurrentUserProfilePanel(UserProfileDto profile, Consumer<UserProfileUpdateRequest> saveAction,
                                   Runnable passwordAction) {
        super(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        this.profile = profile;
        this.saveAction = saveAction;
        this.passwordAction = passwordAction;
        build();
    }

    private void build() {
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_MD, Theme.SPACE_LG,
                Theme.SPACE_MD, Theme.SPACE_LG));
        add(buildHeader(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);
        fill();
        setEditable(false);
    }

    private JPanel buildHeader() {
        var header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        var title = new JLabel("Mon profil et ma session",
                Theme.symbol(Theme.Symbol.PROFILE, 29, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.titleFont());
        title.setForeground(Theme.TEXT);
        var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_SM, 0));
        actions.setOpaque(false);
        var password = Theme.actionButton("Changer le mot de passe", Theme.Symbol.PASSWORD, false);
        var edit = Theme.actionButton("Modifier mes informations", Theme.Symbol.EDIT, true);
        password.addActionListener(event -> passwordAction.run());
        edit.addActionListener(event -> setEditable(true));
        actions.add(password); actions.add(edit);
        if (profile.role() == RoleType.ADMIN) {
            title.setFont(Theme.font(Font.BOLD, 25));
            header.add(title, BorderLayout.NORTH);
            header.add(actions, BorderLayout.SOUTH);
        } else {
            header.add(title, BorderLayout.WEST);
            header.add(actions, BorderLayout.EAST);
        }
        return header;
    }

    private JScrollPane buildContent() {
        var content = new JPanel(new BorderLayout(Theme.SPACE_LG, 0));
        content.setBackground(Theme.BACKGROUND);
        content.add(buildSessionCard(), BorderLayout.WEST);

        boolean stacked = profile.role() == RoleType.ADMIN;
        var details = new JPanel(stacked ? new BorderLayout(0, Theme.SPACE_MD)
                : new GridLayout(1, 2, Theme.SPACE_LG, 0));
        details.setOpaque(false);
        details.add(buildPersonalCard(), BorderLayout.NORTH);
        details.add(buildProfessionalCard(), BorderLayout.CENTER);
        content.add(details, BorderLayout.CENTER);

        var scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        return scroll;
    }

    private JPanel buildSessionCard() {
        var card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.SURFACE);
        card.setPreferredSize(new Dimension(330, 0));
        card.setBorder(Theme.cardBorder());

        var avatar = new JLabel(Theme.avatar(profile.role(), profile.sexe(), 145), JLabel.CENTER);
        avatar.setAlignmentX(CENTER_ALIGNMENT);
        var name = new JLabel(profile.nom() + " " + safe(profile.prenom()), JLabel.CENTER);
        name.setFont(Theme.font(java.awt.Font.BOLD, 21));
        name.setForeground(Theme.TEXT);
        name.setAlignmentX(CENTER_ALIGNMENT);
        var role = new JLabel(roleLabel(), JLabel.CENTER);
        role.setFont(Theme.font(java.awt.Font.BOLD, 14));
        role.setForeground(Theme.ACCENT);
        role.setAlignmentX(CENTER_ALIGNMENT);
        card.add(avatar); card.add(name); card.add(role);
        card.add(javax.swing.Box.createVerticalStrut(Theme.SPACE_MD));
        card.add(sessionLine("Identifiant", "#" + profile.id(), Theme.Symbol.ID_CARD));
        card.add(sessionLine("Login", "@" + profile.login(), Theme.Symbol.PROFILE));
        card.add(sessionLine("Sexe", display(profile.sexe()), Theme.Symbol.SEX));
        card.add(sessionLine("Session ouverte", Theme.formatDateTime(profile.debutSession()), Theme.Symbol.CLOCK));
        card.add(sessionLine("Connexion précédente", Theme.formatDateTime(profile.derniereConnexion()),
                Theme.Symbol.REFRESH));
        var privileges = new StringJoiner(", ");
        profile.privileges().forEach(privileges::add);
        card.add(sessionLine("Privilèges", privileges.length() == 0 ? "Aucun" : privileges.toString(),
                Theme.Symbol.PASSWORD));
        return card;
    }

    private JPanel buildPersonalCard() {
        var card = card("Informations personnelles", Theme.Symbol.PROFILE);
        addField(card, "Nom", nom, Theme.Symbol.PROFILE);
        addField(card, "Prénom", prenom, Theme.Symbol.PROFILE);
        addField(card, "Email", email, Theme.Symbol.EMAIL);
        addField(card, "Téléphone", telephone, Theme.Symbol.PHONE);
        addField(card, "CIN", cin, Theme.Symbol.ID_CARD);
        addField(card, "Adresse", adresse, Theme.Symbol.ADDRESS);
        addField(card, "Date de naissance", naissance, Theme.Symbol.CALENDAR);
        editActions.setOpaque(false);
        var cancel = Theme.actionButton("Annuler", Theme.Symbol.CANCEL_ACTION, false);
        var save = Theme.actionButton("Enregistrer", Theme.Symbol.SAVE, true);
        cancel.addActionListener(event -> { fill(); setEditable(false); });
        save.addActionListener(event -> saveProfile());
        editActions.add(cancel);
        editActions.add(save);
        card.add(editActions);
        return card;
    }

    private JPanel buildProfessionalCard() {
        var card = card("Informations professionnelles", Theme.Symbol.WORK);
        card.add(valueLine("Rôle applicatif", roleLabel(), Theme.Symbol.PROFILE));
        card.add(valueLine("Date de naissance", Theme.formatDate(profile.dateNaissance()), Theme.Symbol.CALENDAR));
        card.add(valueLine("Avatar", display(profile.avatar()), Theme.Symbol.PROFILE));
        profile.informationsProfessionnelles().forEach((label, value) ->
                card.add(valueLine(label, value, professionalSymbol(label))));
        return card;
    }

    private JPanel card(String title, Theme.Symbol symbol) {
        var card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());
        var heading = new JLabel(title, Theme.symbol(symbol, 20, Theme.ACCENT), JLabel.LEFT);
        heading.setFont(Theme.font(java.awt.Font.BOLD, 18));
        heading.setForeground(Theme.TEXT);
        heading.setAlignmentX(LEFT_ALIGNMENT);
        card.add(heading);
        card.add(javax.swing.Box.createVerticalStrut(Theme.SPACE_SM));
        return card;
    }

    private JPanel sessionLine(String label, String value, Theme.Symbol symbol) {
        var line = new JPanel(new BorderLayout(Theme.SPACE_SM, 2));
        line.setOpaque(false);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        var key = new JLabel(label, Theme.symbol(symbol, 15, Theme.PRIMARY), JLabel.LEFT);
        key.setFont(Theme.font(java.awt.Font.BOLD, 12));
        key.setForeground(Theme.TEXT_MUTED);
        var content = new JLabel("<html>" + html(value) + "</html>");
        content.setFont(Theme.font(java.awt.Font.PLAIN, 12));
        content.setForeground(Theme.TEXT);
        line.add(key, BorderLayout.NORTH); line.add(content, BorderLayout.CENTER);
        return line;
    }

    private JPanel valueLine(String label, String value, Theme.Symbol symbol) {
        var line = new JPanel(new BorderLayout(Theme.SPACE_SM, 0));
        line.setOpaque(false);
        line.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        var key = new JLabel(label, Theme.symbol(symbol, 14, Theme.PRIMARY), JLabel.LEFT);
        key.setFont(Theme.font(java.awt.Font.BOLD, 12));
        key.setForeground(Theme.TEXT_MUTED);
        var content = new JLabel("<html>" + html(display(value)) + "</html>", JLabel.RIGHT);
        content.setFont(Theme.font(java.awt.Font.PLAIN, 12));
        content.setForeground(Theme.TEXT);
        line.add(key, BorderLayout.WEST); line.add(content, BorderLayout.CENTER);
        return line;
    }

    private void addField(JPanel card, String label, java.awt.Component field, Theme.Symbol symbol) {
        var caption = new JLabel(label, Theme.symbol(symbol, 14, Theme.PRIMARY), JLabel.LEFT);
        caption.setFont(Theme.font(java.awt.Font.BOLD, 13));
        caption.setAlignmentX(LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.FIELD_HEIGHT));
        card.add(caption); card.add(field); card.add(javax.swing.Box.createVerticalStrut(Theme.SPACE_XS));
    }

    private void saveProfile() {
        try {
            saveAction.accept(new UserProfileUpdateRequest(nom.getText(), prenom.getText(),
                    email.getText(), adresse.getText(), cin.getText(), telephone.getText(),
                    profile.sexe(), naissance.getDate()));
        } catch (RuntimeException exception) {
            Alert.error(this, exception.getMessage());
        }
    }

    private void fill() {
        nom.setText(safe(profile.nom())); prenom.setText(safe(profile.prenom()));
        email.setText(safe(profile.email())); telephone.setText(safe(profile.telephone()));
        cin.setText(safe(profile.cin())); adresse.setText(safe(profile.adresse()));
        naissance.setDate(profile.dateNaissance());
    }

    private void setEditable(boolean editable) {
        if (profile.role() == RoleType.ADMIN) {
            editActions.setVisible(editable);
            naissance.getField().setDisabledTextColor(Theme.TEXT);
        }
        for (var field : new CustomTextField[]{nom, prenom, email, telephone, cin, adresse}) {
            if (profile.role() == RoleType.ADMIN) field.setDisabledTextColor(Theme.TEXT);
            field.setEditable(editable); field.setEnabled(editable);
        }
        naissance.setEditable(editable);
    }

    private String roleLabel() {
        if (profile.role() == null) return "Aucun rôle";
        return switch (profile.role()) {
            case ADMIN -> "Administrateur";
            case MEDECIN -> "Médecin";
            case SECRETAIRE -> "Secrétaire";
        };
    }

    private Theme.Symbol professionalSymbol(String label) {
        if (label.contains("Salaire") || label.contains("Prime")) return Theme.Symbol.FINANCE;
        if (label.contains("Date")) return Theme.Symbol.CALENDAR;
        if (label.contains("ordre") || label.contains("Matricule")) return Theme.Symbol.ID_CARD;
        return Theme.Symbol.WORK;
    }

    private static CustomTextField field(String hint) {
        var value = new CustomTextField(hint); Theme.style(value); return value;
    }

    private static CustomDateField birthDateField() {
        var value = new CustomDateField();
        value.setDateRange(LocalDate.of(1900, 1, 1), LocalDate.now());
        return value;
    }

    private String safe(String value) { return value == null ? "" : value; }
    private String display(Object value) {
        return value == null || value.toString().isBlank() ? "Non renseigné" : value.toString();
    }
    private String html(String value) {
        return display(value).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
