package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.ui.modules.patient.model.AntecedentTableModel;
import ma.dentalPro.ui.view.palette.Theme;

/** Écran de gestion du référentiel utilisé dans les dossiers patients. */
public final class AntecedentsView extends JPanel {
    public interface Actions {
        List<AntecedentDto> load();
        void add();
        void edit(AntecedentDto item);
        void delete(AntecedentDto item);
        void back();
    }
    private final Actions actions;
    private final AntecedentTableModel model = new AntecedentTableModel();
    private final JTable table = new JTable(model);

    public AntecedentsView(Actions actions) {
        super(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        this.actions = actions; setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_LG, Theme.SPACE_LG,
                Theme.SPACE_LG, Theme.SPACE_LG));
        var header = new JPanel(new BorderLayout()); header.setOpaque(false);
        var title = new JLabel("Référentiel des antécédents",
                Theme.symbol(Theme.Symbol.ANTECEDENT, 28, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.titleFont()); title.setForeground(Theme.TEXT);
        var description = new JLabel("Définissez les risques à contrôler avant les soins dentaires.");
        description.setForeground(Theme.TEXT_MUTED);
        var headings = new JPanel(new java.awt.GridLayout(0, 1)); headings.setOpaque(false);
        headings.add(title); headings.add(description); header.add(headings, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);
        table.setRowHeight(38); table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true); table.getTableHeader().setFont(Theme.font(java.awt.Font.BOLD, 14));
        add(new JScrollPane(table), BorderLayout.CENTER);
        var tools = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0)); tools.setOpaque(false);
        var back = Theme.actionButton("Patients", Theme.Symbol.BACK, false);
        var add = Theme.actionButton("Nouvel antécédent", Theme.Symbol.ADD, true);
        var edit = Theme.actionButton("Modifier", Theme.Symbol.EDIT, false);
        var delete = Theme.actionButton("Supprimer", Theme.Symbol.DELETE, false);
        back.addActionListener(e -> actions.back()); add.addActionListener(e -> actions.add());
        edit.addActionListener(e -> { var selected = selected(); if (selected != null) actions.edit(selected); });
        delete.addActionListener(e -> { var selected = selected(); if (selected != null) actions.delete(selected); });
        tools.add(back); tools.add(add); tools.add(edit); tools.add(delete); add(tools, BorderLayout.SOUTH);
        refresh();
    }
    public void refresh() { model.setRows(actions.load()); }
    private AntecedentDto selected() {
        var row = table.getSelectedRow();
        return row < 0 ? null : model.getAt(table.convertRowIndexToModel(row));
    }
}
