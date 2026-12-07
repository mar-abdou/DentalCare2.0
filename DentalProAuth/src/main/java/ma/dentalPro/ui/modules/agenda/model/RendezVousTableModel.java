package ma.dentalPro.ui.modules.agenda.model;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.dentalPro.domain.enums.StatutRdv;
import ma.dentalPro.dto.agenda.response.RendezVousDto;

/** Modèle de données de la JTable des rendez-vous d'une journée. */
public class RendezVousTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "Horaire", "Patient", "Téléphone", "Motif", "Statut", "Arrivée"
    };
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final List<RendezVousDto> rendezVous = new ArrayList<>();

    public void setRendezVous(List<RendezVousDto> values) {
        rendezVous.clear();
        if (values != null) rendezVous.addAll(values);
        fireTableDataChanged();
    }

    public RendezVousDto getRendezVousAt(int row) {
        return row < 0 || row >= rendezVous.size() ? null : rendezVous.get(row);
    }

    @Override public int getRowCount() { return rendezVous.size(); }
    @Override public int getColumnCount() { return COLUMNS.length; }
    @Override public String getColumnName(int column) { return COLUMNS[column]; }
    @Override public boolean isCellEditable(int row, int column) { return false; }

    @Override
    public Object getValueAt(int row, int column) {
        var rdv = rendezVous.get(row);
        return switch (column) {
            case 0 -> HEURE.format(rdv.debut()) + " - " + HEURE.format(rdv.fin());
            case 1 -> rdv.patientNomComplet();
            case 2 -> rdv.patientTelephone() == null ? "" : rdv.patientTelephone();
            case 3 -> rdv.motif() == null ? "" : rdv.motif();
            case 4 -> libelle(rdv.statut());
            case 5 -> rdv.heureArrivee() == null ? "" : HEURE.format(rdv.heureArrivee());
            default -> null;
        };
    }

    /** Libellé français d'un statut, partagé avec l'écran d'agenda. */
    public static String libelle(StatutRdv statut) {
        if (statut == null) return "";
        return switch (statut) {
            case PLANIFIE -> "Planifié";
            case CONFIRME -> "Confirmé";
            case ARRIVE -> "Arrivé";
            case EN_COURS -> "En cours";
            case TERMINE -> "Terminé";
            case ANNULE -> "Annulé";
            case ABSENT -> "Absent";
        };
    }
}
