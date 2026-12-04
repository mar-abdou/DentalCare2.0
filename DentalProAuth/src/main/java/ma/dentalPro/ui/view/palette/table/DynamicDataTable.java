package ma.dentalPro.ui.view.palette.table;

import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableModel;
import ma.dentalPro.ui.view.palette.Theme;

/** JTable réutilisable, centrée et redimensionnée selon l'espace visible. */
public class DynamicDataTable extends JPanel {
    private final JTable table;
    private final JScrollPane scrollPane;
    private int targetVisibleRows = 10;

    public DynamicDataTable(TableModel model) {
        super(new BorderLayout());
        table = new JTable(model);
        table.setFont(Theme.font(java.awt.Font.PLAIN, 14));
        table.setForeground(Theme.TEXT);
        table.setBackground(Theme.SURFACE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSelectionAllowed(true);
        table.setColumnSelectionAllowed(false);
        table.setFillsViewportHeight(true);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(Theme.BORDER);

        var centered = new DefaultTableCellRenderer();
        centered.setHorizontalAlignment(SwingConstants.CENTER);
        centered.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        table.setDefaultRenderer(Object.class, centered);
        table.setDefaultRenderer(Number.class, centered);

        var header = table.getTableHeader();
        header.setFont(Theme.font(java.awt.Font.BOLD, 15));
        header.setForeground(Theme.TEXT);
        header.setBackground(Theme.ACCENT_SOFT);
        header.setPreferredSize(new Dimension(0, 52));
        ((DefaultTableCellRenderer) header.getDefaultRenderer())
                .setHorizontalAlignment(JLabel.CENTER);
        header.setReorderingAllowed(false);

        scrollPane = new JScrollPane(table);
        scrollPane.setBorder(Theme.cardBorder());
        scrollPane.getViewport().setBackground(Theme.SURFACE);
        add(scrollPane, BorderLayout.CENTER);
        scrollPane.getViewport().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent event) { adjustRowHeight(); }
        });
        adjustRowHeight();
    }

    public JTable getTable() { return table; }
    public JScrollPane getScrollPane() { return scrollPane; }

    public void setTargetVisibleRows(int rows) {
        targetVisibleRows = Math.max(1, rows);
        adjustRowHeight();
    }

    public int selectedModelRow() {
        int selected = table.getSelectedRow();
        return selected < 0 ? -1 : table.convertRowIndexToModel(selected);
    }

    public void adjustRowHeight() {
        int available = scrollPane.getViewport().getExtentSize().height;
        int calculated = available <= 0 ? 46 : available / targetVisibleRows;
        table.setRowHeight(Math.max(36, Math.min(62, calculated)));
        float fontSize = table.getRowHeight() >= 50 ? 15F : 14F;
        table.setFont(Theme.font(java.awt.Font.PLAIN, fontSize));
    }
}
