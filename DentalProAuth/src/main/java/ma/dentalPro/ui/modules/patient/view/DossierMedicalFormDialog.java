package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;
import ma.dentalPro.dto.patient.request.DossierMedicalUpdateRequest;
import ma.dentalPro.dto.patient.response.DossierMedicalDto;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

/** Formulaire limité aux informations administratives du dossier médical. */
public final class DossierMedicalFormDialog extends javax.swing.JDialog {
    private final JTextField numero = new JTextField();
    private final JTextField medecin = new JTextField();
    private final DossierMedicalDto dossier;

    private DossierMedicalFormDialog(Component owner, DossierMedicalDto dossier,
                                     Consumer<DossierMedicalUpdateRequest> action) {
        super(javax.swing.SwingUtilities.getWindowAncestor(owner), "Modifier le dossier médical",
                ModalityType.APPLICATION_MODAL);
        this.dossier = dossier;
        setSize(520, 270); setLocationRelativeTo(owner);
        setLayout(new java.awt.BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        var form = new JPanel(new GridLayout(0, 2, Theme.SPACE_SM, Theme.SPACE_SM));
        form.setBackground(Theme.SURFACE); form.setBorder(Theme.cardBorder());
        form.add(new JLabel("Numéro du dossier *")); form.add(numero);
        form.add(new JLabel("Identifiant du médecin")); form.add(medecin);
        numero.setText(dossier.numero());
        medecin.setText(dossier.medecinCreateurId() == null ? "" : dossier.medecinCreateurId().toString());
        add(form, java.awt.BorderLayout.CENTER);
        var buttons = new JPanel();
        var save = Theme.actionButton("Enregistrer", Theme.Symbol.SAVE, true);
        var cancel = Theme.actionButton("Annuler", Theme.Symbol.CANCEL_ACTION, false);
        save.addActionListener(event -> {
            try { action.accept(request()); dispose(); }
            catch (RuntimeException exception) {
                Alert.error(this, exception.getMessage());
            }
        });
        cancel.addActionListener(event -> dispose());
        buttons.add(save); buttons.add(cancel); add(buttons, java.awt.BorderLayout.SOUTH);
    }

    public static void show(Component owner, DossierMedicalDto dossier,
                            Consumer<DossierMedicalUpdateRequest> action) {
        new DossierMedicalFormDialog(owner, dossier, action).setVisible(true);
    }

    private DossierMedicalUpdateRequest request() {
        Long medecinId = null;
        if (!medecin.getText().isBlank()) {
            try { medecinId = Long.valueOf(medecin.getText().trim()); }
            catch (NumberFormatException exception) {
                throw new IllegalArgumentException("L'identifiant du médecin doit être numérique");
            }
        }
        return new DossierMedicalUpdateRequest(dossier.id(), numero.getText().trim(), medecinId);
    }
}
