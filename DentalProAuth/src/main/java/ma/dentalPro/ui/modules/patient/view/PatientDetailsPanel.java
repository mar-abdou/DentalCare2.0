package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import javax.swing.*;

import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.patient.response.PatientDetailsDto;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.ui.view.palette.Theme;

public class PatientDetailsPanel extends JPanel {

    private final boolean clinicalAccess;

    // Constructeur simple

    public PatientDetailsPanel(
            PatientDetailsDto patient,
            Runnable back,
            Runnable medicalRecord
    ) {

        this(patient, back, medicalRecord, null);
    }

    // Constructeur complet

    public PatientDetailsPanel(
            PatientDetailsDto patient,
            Runnable back,
            Runnable medicalRecord,
            Runnable edit
    ) {

        if (patient == null) {

            throw new IllegalArgumentException(
                    "Le patient est obligatoire"
            );
        }

        var principal = ApplicationContext
                .getInstance()
                .getBean(AuthService.class)
                .getCurrentPrincipal();

        this.clinicalAccess = principal != null
                && principal.role() == RoleType.MEDECIN;

        setLayout(
                new BorderLayout(
                        Theme.SPACE_MD,
                        Theme.SPACE_MD
                )
        );

        setBackground(Theme.BACKGROUND);

        setBorder(
                BorderFactory.createEmptyBorder(
                        Theme.SPACE_LG,
                        Theme.SPACE_LG,
                        Theme.SPACE_LG,
                        Theme.SPACE_LG
                )
        );

        add(
                buildHeader(patient, back, edit),
                BorderLayout.NORTH
        );

        add(
                buildProfile(patient),
                BorderLayout.CENTER
        );

        add(
                buildFooter(patient, medicalRecord),
                BorderLayout.SOUTH
        );
    }

    // Construction de l'en-tête

    private JPanel buildHeader(
            PatientDetailsDto patient,
            Runnable back,
            Runnable edit
    ) {

        var header = new JPanel(
                new BorderLayout(
                        Theme.SPACE_MD,
                        Theme.SPACE_SM
                )
        );

        header.setOpaque(false);

        var title = new JLabel(
                "Profil de " + patient.nomComplet(),
                Theme.symbol(
                        Theme.Symbol.DETAILS,
                        28,
                        Theme.ACCENT
                ),
                JLabel.LEFT
        );

        title.setFont(Theme.titleFont());

        title.setForeground(Theme.TEXT);

        var backButton = Theme.actionButton(
                "Retour aux patients",
                Theme.Symbol.BACK,
                false
        );

        backButton.addActionListener(
                event -> back.run()
        );

        header.add(
                backButton,
                BorderLayout.WEST
        );

        header.add(
                title,
                BorderLayout.CENTER
        );

        // Modification autorisée pour un patient actif

        if (edit != null && !patient.archive()) {

            var editButton = Theme.actionButton(
                    "Modifier ce profil",
                    Theme.Symbol.EDIT,
                    false
            );

            editButton.addActionListener(
                    event -> edit.run()
            );

            header.add(
                    editButton,
                    BorderLayout.EAST
            );
        }

        return header;
    }

    // Construction du profil administratif

    private JPanel buildProfile(
            PatientDetailsDto patient
    ) {

        var profile = new JPanel(
                new BorderLayout(
                        Theme.SPACE_LG,
                        Theme.SPACE_MD
                )
        );

        profile.setOpaque(false);

        profile.add(
                buildIdentityCard(patient),
                BorderLayout.WEST
        );

        var content = new JPanel();

        content.setLayout(
                new BoxLayout(
                        content,
                        BoxLayout.Y_AXIS
                )
        );

        content.setBackground(Theme.BACKGROUND);

        // Section identité

        content.add(
                buildIdentitySection(patient)
        );

        content.add(
                Box.createVerticalStrut(
                        Theme.SPACE_MD
                )
        );

        // Section coordonnées

        content.add(
                buildContactSection(patient)
        );

        content.add(
                Box.createVerticalStrut(
                        Theme.SPACE_MD
                )
        );

        // Section assurance

        content.add(
                buildInsuranceSection(patient)
        );

        content.add(
                Box.createVerticalStrut(
                        Theme.SPACE_MD
                )
        );

        // Section contact d'urgence

        content.add(
                buildEmergencySection(patient)
        );

        // Section médicale réservée au médecin

        if (clinicalAccess) {

            content.add(
                    Box.createVerticalStrut(
                            Theme.SPACE_MD
                    )
            );

            content.add(
                    buildClinicalSection(patient)
            );
        }

        var scrollPane = new JScrollPane(content);

        scrollPane.setBorder(null);

        scrollPane.getVerticalScrollBar()
                .setUnitIncrement(20);

        scrollPane.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );

        profile.add(
                scrollPane,
                BorderLayout.CENTER
        );

        return profile;
    }

    // Carte d'identité du patient

    private JPanel buildIdentityCard(
            PatientDetailsDto patient
    ) {

        var card = new JPanel();

        card.setLayout(
                new BoxLayout(card, BoxLayout.Y_AXIS)
        );

        card.setBackground(Theme.SURFACE);

        card.setBorder(Theme.cardBorder());

        card.setPreferredSize(
                new Dimension(240, 400)
        );

        var avatar = new JLabel(
                Theme.avatar(
                        RoleType.SECRETAIRE,
                        patient.sexe(),
                        180
                ),
                JLabel.CENTER
        );

        avatar.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        var name = new JLabel(
                patient.nomComplet()
        );

        name.setFont(
                Theme.font(Font.BOLD, 18)
        );

        name.setForeground(Theme.TEXT);

        name.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        var identifier = new JLabel(
                "Patient N° " + patient.id()
        );

        identifier.setForeground(
                Theme.TEXT_MUTED
        );

        identifier.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        // Statut administratif

        var status = new JLabel(
                patient.archive()
                        ? "PATIENT ARCHIVÉ"
                        : "PATIENT ACTIF"
        );

        status.setFont(
                Theme.font(Font.BOLD, 14)
        );

        status.setForeground(
                patient.archive()
                        ? Theme.WARNING
                        : Theme.SUCCESS
        );

        status.setAlignmentX(
                Component.CENTER_ALIGNMENT
        );

        card.add(avatar);

        card.add(
                Box.createVerticalStrut(
                        Theme.SPACE_MD
                )
        );

        card.add(name);

        card.add(
                Box.createVerticalStrut(
                        Theme.SPACE_XS
                )
        );

        card.add(identifier);

        card.add(
                Box.createVerticalStrut(
                        Theme.SPACE_MD
                )
        );

        card.add(status);

        card.add(
                Box.createVerticalGlue()
        );

        return card;
    }

    // Informations personnelles

    private JPanel buildIdentitySection(
            PatientDetailsDto patient
    ) {

        var fields = createFieldsPanel();

        addField(
                fields,
                "Identifiant patient",
                patient.id(),
                Theme.Symbol.ID_CARD
        );

        addField(
                fields,
                "Nom",
                patient.nom(),
                Theme.Symbol.PATIENT
        );

        addField(
                fields,
                "Prénom",
                patient.prenom(),
                Theme.Symbol.PATIENT
        );

        addField(
                fields,
                "CIN",
                patient.cin(),
                Theme.Symbol.ID_CARD
        );

        // Nouveau champ passeport

        addField(
                fields,
                "Numéro de passeport",
                patient.passeport(),
                Theme.Symbol.ID_CARD
        );

        addField(
                fields,
                "Date de naissance",
                patient.dateNaissance() == null

                        ? null

                        : Theme.formatDate(
                        patient.dateNaissance()
                ),

                Theme.Symbol.CALENDAR
        );

        addField(
                fields,
                "Âge",
                patient.age() == null
                        ? null
                        : patient.age() + " ans",
                Theme.Symbol.CALENDAR
        );

        addField(
                fields,
                "Sexe",
                patient.sexe(),
                Theme.Symbol.SEX
        );

        addField(
                fields,
                "Profession",
                patient.profession(),
                Theme.Symbol.WORK
        );

        addField(
                fields,
                "Statut administratif",
                patient.statutAdministratif(),
                Theme.Symbol.PATIENT
        );

        return createSection(
                "Informations personnelles",
                Theme.Symbol.PATIENT,
                fields
        );
    }

    // Coordonnées du patient

    private JPanel buildContactSection(
            PatientDetailsDto patient
    ) {

        var fields = createFieldsPanel();

        addField(
                fields,
                "Téléphone",
                patient.telephone(),
                Theme.Symbol.PHONE
        );

        addField(
                fields,
                "Adresse email",
                patient.email(),
                Theme.Symbol.EMAIL
        );

        addField(
                fields,
                "Adresse",
                patient.adresse(),
                Theme.Symbol.ADDRESS
        );

        return createSection(
                "Coordonnées du patient",
                Theme.Symbol.PHONE,
                fields
        );
    }

    // Informations d'assurance et de mutuelle

    private JPanel buildInsuranceSection(
            PatientDetailsDto patient
    ) {

        var fields = createFieldsPanel();

        addField(
                fields,
                "Mutuelle",
                patient.mutuelle(),
                Theme.Symbol.INSURANCE
        );

        addField(
                fields,
                "Numéro d'assurance",
                patient.numeroAssurance(),
                Theme.Symbol.INSURANCE
        );

        return createSection(
                "Assurance et mutuelle",
                Theme.Symbol.INSURANCE,
                fields
        );
    }

    // Contact d'urgence

    private JPanel buildEmergencySection(
            PatientDetailsDto patient
    ) {

        var fields = createFieldsPanel();

        addField(
                fields,
                "Nom du contact",
                patient.contactUrgenceNom(),
                Theme.Symbol.EMERGENCY
        );

        addField(
                fields,
                "Téléphone du contact",
                patient.contactUrgenceTelephone(),
                Theme.Symbol.PHONE
        );

        return createSection(
                "Contact d'urgence",
                Theme.Symbol.EMERGENCY,
                fields
        );
    }

    // Informations médicales

    private JPanel buildClinicalSection(
            PatientDetailsDto patient
    ) {

        var fields = createFieldsPanel();

        addField(
                fields,
                "Groupe sanguin",
                patient.groupeSanguin(),
                Theme.Symbol.BLOOD
        );

        String antecedents =
                patient.antecedents() == null
                        || patient.antecedents().isEmpty()

                        ? "Aucun antécédent renseigné"

                        : patient.antecedents()
                        .stream()
                        .map(item -> item.libelle())
                        .filter(
                                java.util.Objects::nonNull
                        )
                        .collect(
                                java.util.stream.Collectors
                                        .joining(", ")
                        );

        addField(
                fields,
                "Antécédents médicaux",
                antecedents,
                Theme.Symbol.ANTECEDENT
        );

        return createSection(
                "Informations médicales",
                Theme.Symbol.DOSSIER,
                fields
        );
    }

    // Création d'un panneau de champs

    private JPanel createFieldsPanel() {

        var fields = new JPanel(
                new GridLayout(
                        0,
                        2,
                        Theme.SPACE_MD,
                        Theme.SPACE_SM
                )
        );

        fields.setOpaque(false);

        return fields;
    }

    // Création d'une section du dossier administratif

    private JPanel createSection(
            String title,
            Theme.Symbol symbol,
            JPanel fields
    ) {

        var section = new JPanel(
                new BorderLayout(
                        0,
                        Theme.SPACE_MD
                )
        );

        section.setBackground(Theme.SURFACE);

        section.setBorder(Theme.cardBorder());

        section.setAlignmentX(
                Component.LEFT_ALIGNMENT
        );

        var heading = new JLabel(
                title,
                Theme.symbol(
                        symbol,
                        20,
                        Theme.ACCENT
                ),
                JLabel.LEFT
        );

        heading.setFont(
                Theme.font(Font.BOLD, 18)
        );

        heading.setForeground(Theme.TEXT);

        section.add(
                heading,
                BorderLayout.NORTH
        );

        section.add(
                fields,
                BorderLayout.CENTER
        );

        return section;
    }

    // Ajouter une information au profil

    private void addField(
            JPanel panel,
            String label,
            Object value,
            Theme.Symbol symbol
    ) {

        var key = new JLabel(
                label,
                Theme.symbol(
                        symbol,
                        15,
                        Theme.PRIMARY
                ),
                JLabel.LEFT
        );

        key.setFont(
                Theme.font(Font.BOLD, 14)
        );

        key.setForeground(Theme.TEXT_MUTED);

        String displayValue =

                value == null
                        || value.toString().isBlank()

                        ? "Non renseigné"

                        : value.toString();

        var valueLabel = new JLabel(
                "<html>"
                        + escapeHtml(displayValue)
                        + "</html>"
        );

        valueLabel.setFont(
                Theme.font(Font.PLAIN, 14)
        );

        valueLabel.setForeground(Theme.TEXT);

        valueLabel.setToolTipText(displayValue);

        panel.add(key);

        panel.add(valueLabel);
    }

    // Protection de l'affichage HTML

    private String escapeHtml(String value) {

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    // Partie inférieure du profil

    private JPanel buildFooter(
            PatientDetailsDto patient,
            Runnable medicalRecord
    ) {

        var footer = new JPanel(
                new BorderLayout(
                        Theme.SPACE_MD,
                        0
                )
        );

        footer.setOpaque(false);

        var information = new JLabel(

                patient.archive()

                        ? "Ce patient est archivé."

                        : "Dossier administratif du patient"
        );

        information.setFont(
                Theme.font(Font.PLAIN, 14)
        );

        information.setForeground(
                patient.archive()
                        ? Theme.WARNING
                        : Theme.TEXT_MUTED
        );

        footer.add(
                information,
                BorderLayout.WEST
        );

        // Accès au dossier médical réservé au médecin

        if (clinicalAccess
                && medicalRecord != null
                && !patient.archive()) {

            var dossierButton = Theme.actionButton(
                    "Ouvrir le dossier médical",
                    Theme.Symbol.DOSSIER,
                    true
            );

            dossierButton.addActionListener(
                    event -> medicalRecord.run()
            );

            footer.add(
                    dossierButton,
                    BorderLayout.EAST
            );
        }

        return footer;
    }
}