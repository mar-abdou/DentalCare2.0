package ma.dentalPro.ui.modules.patient.model;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.dentalPro.dto.patient.response.PatientSummaryDto;

/** Modèle de données de la JTable des patients. */
public class PatientTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "ID", "Patient", "Âge", "Sexe", "Ville", "Téléphone", "Email", "Dossier"
    };
    private final List<PatientSummaryDto> patients = new ArrayList<>();

    public void setPatients(List<PatientSummaryDto> values) {
        patients.clear();
        if (values != null) patients.addAll(values);
        fireTableDataChanged();
    }

    public PatientSummaryDto getPatientAt(int row) {
        return row < 0 || row >= patients.size() ? null : patients.get(row);
    }

    @Override public int getRowCount() { return patients.size(); }
    @Override public int getColumnCount() { return COLUMNS.length; }
    @Override public String getColumnName(int column) { return COLUMNS[column]; }
    @Override public boolean isCellEditable(int row, int column) { return false; }

    @Override
    public Object getValueAt(int row, int column) {
        var patient = patients.get(row);
        return switch (column) {
            case 0 -> patient.id();
            case 1 -> patient.nomComplet();
            case 2 -> patient.age();
            case 3 -> patient.sexe();
            case 4 -> patient.ville();
            case 5 -> patient.telephone();
            case 6 -> patient.email();
            case 7 -> patient.numeroDossier();
            default -> null;
        };
    }
}
