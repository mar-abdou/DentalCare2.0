package ma.dentalPro.ui.modules.documents;

import javax.swing.table.AbstractTableModel;
import ma.dentalPro.dto.documents.DocumentPage;
import java.util.List;

public final class DocumentTableModel
        extends AbstractTableModel {

    private DocumentPage data =
            new DocumentPage(List.of(), List.of(), 0);

    public void set(DocumentPage p) {
        data = p;
        fireTableStructureChanged();
    }

    @Override
    public int getRowCount() {
        return data.rows().size();
    }

    @Override
    public int getColumnCount() {
        return data.columns().size();
    }

    @Override
    public String getColumnName(int c) {
        return data.columns().get(c);
    }

    @Override
    public Object getValueAt(int r, int c) {
        return data.rows().get(r).get(c);
    }
}