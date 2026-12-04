package ma.dentalPro.ui.modules.patient.model;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.dentalPro.dto.patient.response.AntecedentDto;

/** Modèle de table du référentiel des antécédents médicaux. */
public final class AntecedentTableModel extends AbstractTableModel {
    private final String[] columns = {"Code", "Type", "Libellé", "Priorité", "Actif"};
    private final List<AntecedentDto> rows = new ArrayList<>();

    public void setRows(List<AntecedentDto> values) {
        rows.clear();
        if (values != null) rows.addAll(values);
        fireTableDataChanged();
    }

    public AntecedentDto getAt(int row) { return rows.get(row); }
    @Override public int getRowCount() { return rows.size(); }
    @Override public int getColumnCount() { return columns.length; }
    @Override public String getColumnName(int column) { return columns[column]; }
    @Override public Object getValueAt(int row, int column) {
        var item = rows.get(row);
        return switch (column) {
            case 0 -> item.code();
            case 1 -> item.type();
            case 2 -> item.libelle();
            case 3 -> item.priorite();
            default -> item.actif() ? "Oui" : "Non";
        };
    }
}
