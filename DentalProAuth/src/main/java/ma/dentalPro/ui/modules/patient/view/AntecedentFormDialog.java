package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;
import ma.dentalPro.domain.enums.PrioriteAntecedent;
import ma.dentalPro.domain.enums.TypeAntecedent;
import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.combos.CustomEnumComboBox;
import ma.dentalPro.ui.view.palette.fields.CustomTextField;

/** Formulaire large et structuré du référentiel d'antécédents. */
public final class AntecedentFormDialog extends JDialog {
    private final CustomTextField code = textField("Code unique, ex. ALL-ANESTH");
    private final CustomTextField libelle = textField("Libellé médical clair");
    private final JTextArea description = new JTextArea(8, 50);
    private final CustomEnumComboBox<TypeAntecedent> type =
            new CustomEnumComboBox<>(TypeAntecedent.class, "Sélectionner le type");
    private final CustomEnumComboBox<PrioriteAntecedent> priorite =
            new CustomEnumComboBox<>(PrioriteAntecedent.class, "Sélectionner la priorité");
    private final JCheckBox actif = new JCheckBox(
            "Disponible immédiatement dans les formulaires patient", true);
    private final JLabel formError = new JLabel(" ");
    private final AntecedentDto current;

    private AntecedentFormDialog(Component owner, AntecedentDto current,
                                 Consumer<AntecedentDto> action) {
        super(javax.swing.SwingUtilities.getWindowAncestor(owner),
                current == null ? "Nouvel antécédent" : "Modifier l'antécédent",
                ModalityType.APPLICATION_MODAL);
        this.current = current;
        setMinimumSize(new Dimension(860, 680));
        setSize(980, 760);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BACKGROUND);
        add(buildHeader(), BorderLayout.NORTH);
        add(buildForm(), BorderLayout.CENTER);
        add(buildFooter(action), BorderLayout.SOUTH);
        if (current != null) fill(current);
    }

    public static void show(Component owner, AntecedentDto item, Consumer<AntecedentDto> action) {
        new AntecedentFormDialog(owner, item, action).setVisible(true);
    }

    private JPanel buildHeader() {
        var header = new JPanel(new BorderLayout(Theme.SPACE_MD, 0));
        header.setBackground(Theme.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(18, Theme.SPACE_LG, 18, Theme.SPACE_LG)));
        var titles = new JPanel(new GridLayout(0, 1));
        titles.setOpaque(false);
        var title = new JLabel(current == null ? "Ajouter un antécédent" : "Modifier l'antécédent",
                Theme.symbol(current == null ? Theme.Symbol.ADD : Theme.Symbol.EDIT,
                        28, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.font(java.awt.Font.BOLD, 28));
        title.setForeground(Theme.TEXT);
        var subtitle = new JLabel(
                "Référentiel médical proposé lors de l'enregistrement et du suivi d'un patient");
        subtitle.setFont(Theme.subtitleFont());
        subtitle.setForeground(Theme.TEXT_MUTED);
        titles.add(title);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);
        header.add(new JLabel(Theme.symbol(Theme.Symbol.ANTECEDENT, 54, Theme.ACCENT)),
                BorderLayout.EAST);
        return header;
    }

    private JPanel buildForm() {
        var page = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        page.setBackground(Theme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_LG, Theme.SPACE_LG, Theme.SPACE_LG, Theme.SPACE_LG));
        var card = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());

        var fields = new JPanel(new GridLayout(2, 2, Theme.SPACE_LG, Theme.SPACE_MD));
        fields.setOpaque(false);
        fields.add(fieldBlock("Code *", Theme.Symbol.ID_CARD, code));
        fields.add(fieldBlock("Type médical *", Theme.Symbol.ANTECEDENT, type));
        fields.add(fieldBlock("Libellé *", Theme.Symbol.DETAILS, libelle));
        fields.add(fieldBlock("Niveau de priorité *", Theme.Symbol.EMERGENCY, priorite));
        card.add(fields, BorderLayout.NORTH);

        description.setFont(Theme.fieldFont());
        description.setForeground(Theme.TEXT);
        description.setBackground(Theme.FIELD_BACKGROUND);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        var descriptionScroll = new JScrollPane(description);
        descriptionScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        descriptionScroll.getVerticalScrollBar().setUnitIncrement(16);
        card.add(fieldBlock("Description et précautions cliniques",
                Theme.Symbol.CERTIFICATE, descriptionScroll), BorderLayout.CENTER);

        actif.setFont(Theme.font(java.awt.Font.BOLD, 14));
        actif.setForeground(Theme.TEXT);
        actif.setOpaque(false);
        card.add(actif, BorderLayout.SOUTH);
        page.add(card, BorderLayout.CENTER);
        formError.setForeground(Theme.ERROR);
        formError.setFont(Theme.errorFont());
        page.add(formError, BorderLayout.SOUTH);
        return page;
    }

    private JPanel buildFooter(Consumer<AntecedentDto> action) {
        var footer = new JPanel(new BorderLayout());
        footer.setBackground(Theme.SURFACE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(12, Theme.SPACE_LG, 12, Theme.SPACE_LG)));
        var hint = new JLabel("* Champs obligatoires");
        hint.setForeground(Theme.TEXT_MUTED);
        footer.add(hint, BorderLayout.WEST);
        var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_SM, 0));
        actions.setOpaque(false);
        var cancel = Theme.actionButton("Annuler", Theme.Symbol.CANCEL_ACTION, false);
        var save = Theme.actionButton(current == null ? "Ajouter l'antécédent" : "Enregistrer",
                current == null ? Theme.Symbol.ADD : Theme.Symbol.SAVE, true);
        cancel.addActionListener(event -> dispose());
        save.addActionListener(event -> save(action));
        actions.add(cancel);
        actions.add(save);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private JPanel fieldBlock(String label, Theme.Symbol symbol, Component field) {
        var block = new JPanel(new BorderLayout(0, Theme.SPACE_XS));
        block.setOpaque(false);
        var caption = new JLabel(label, Theme.symbol(symbol, 16, Theme.PRIMARY), JLabel.LEFT);
        caption.setFont(Theme.font(java.awt.Font.BOLD, 14));
        caption.setIconTextGap(Theme.SPACE_XS);
        block.add(caption, BorderLayout.NORTH);
        block.add(field, BorderLayout.CENTER);
        return block;
    }

    private void save(Consumer<AntecedentDto> action) {
        clearErrors();
        try {
            action.accept(toDto());
            dispose();
        } catch (IllegalArgumentException exception) {
            formError.setText(exception.getMessage());
            Theme.showFieldError(code, code.getText().isBlank());
            Theme.showFieldError(libelle, libelle.getText().isBlank());
            Theme.showFieldError(type, type.getSelectedEnum() == null);
            Theme.showFieldError(priorite, priorite.getSelectedEnum() == null);
        } catch (RuntimeException exception) {
            Alert.error(this, exception.getMessage());
        }
    }

    private AntecedentDto toDto() {
        if (code.getText().isBlank() || libelle.getText().isBlank())
            throw new IllegalArgumentException("Le code et le libellé sont obligatoires");
        if (type.getSelectedEnum() == null || priorite.getSelectedEnum() == null)
            throw new IllegalArgumentException("Le type et la priorité doivent être sélectionnés");
        return new AntecedentDto(current == null ? null : current.id(), code.getText().trim(),
                type.getSelectedEnum(), libelle.getText().trim(),
                description.getText().trim(), priorite.getSelectedEnum(), actif.isSelected());
    }

    private void fill(AntecedentDto item) {
        code.setText(item.code());
        type.setSelectedEnum(item.type());
        libelle.setText(item.libelle());
        priorite.setSelectedEnum(item.priorite());
        description.setText(item.description());
        actif.setSelected(item.actif());
    }

    private void clearErrors() {
        formError.setText(" ");
        Theme.showFieldError(code, false);
        Theme.showFieldError(libelle, false);
        Theme.showFieldError(type, false);
        Theme.showFieldError(priorite, false);
    }

    private static CustomTextField textField(String hint) {
        var field = new CustomTextField(hint);
        Theme.style(field);
        return field;
    }
}
