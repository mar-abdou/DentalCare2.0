package ma.dentalPro.ui.modules.agenda.model;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.dentalPro.dto.agenda.response.FileAttenteDto;

/** Modèle de données de la JTable de la file d'attente. */
public class FileAttenteTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"N°", "Patient", "Arrivée", "RDV prévu", "Motif"};
    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm");

    private final List<FileAttenteDto> file = new ArrayList<>();

    public void setFile(List<FileAttenteDto> values) {
        file.clear();
        if (values != null) file.addAll(values);
        fireTableDataChanged();
    }

    public FileAttenteDto getAt(int row) {
        return row < 0 || row >= file.size() ? null : file.get(row);
    }

    @Override public int getRowCount() { return file.size(); }
    @Override public int getColumnCount() { return COLUMNS.length; }
    @Override public String getColumnName(int column) { return COLUMNS[column]; }
    @Override public boolean isCellEditable(int row, int column) { return false; }

    @Override
    public Object getValueAt(int row, int column) {
        var item = file.get(row);
        return switch (column) {
            case 0 -> item.position();
            case 1 -> item.patientNomComplet();
            case 2 -> item.heureArrivee() == null ? "" : HEURE.format(item.heureArrivee());
            case 3 -> item.heureRdv() == null ? "" : HEURE.format(item.heureRdv());
            case 4 -> item.motif() == null ? "" : item.motif();
            default -> null;
        };
    }
}