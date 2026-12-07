package ma.dentalPro.ui.modules.agenda.model;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.dentalPro.dto.agenda.response.IndisponibiliteDto;
import ma.dentalPro.ui.view.palette.Theme;

/** Modèle de données de la JTable des indisponibilités d'un médecin. */
public class IndisponibiliteTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"Début", "Fin", "Motif"};

    private final List<IndisponibiliteDto> indisponibilites = new ArrayList<>();

    public void setIndisponibilites(List<IndisponibiliteDto> values) {
        indisponibilites.clear();
        if (values != null) indisponibilites.addAll(values);
        fireTableDataChanged();
    }

    public IndisponibiliteDto getIndisponibiliteAt(int row) {
        return row < 0 || row >= indisponibilites.size() ? null : indisponibilites.get(row);
    }

    @Override public int getRowCount() { return indisponibilites.size(); }
    @Override public int getColumnCount() { return COLUMNS.length; }
    @Override public String getColumnName(int column) { return COLUMNS[column]; }
    @Override public boolean isCellEditable(int row, int column) { return false; }

    @Override
    public Object getValueAt(int row, int column) {
        var item = indisponibilites.get(row);
        return switch (column) {
            case 0 -> Theme.formatDateTime(item.debut());
            case 1 -> Theme.formatDateTime(item.fin());
            case 2 -> item.motif() == null ? "" : item.motif();
            default -> null;
        };
    }
}