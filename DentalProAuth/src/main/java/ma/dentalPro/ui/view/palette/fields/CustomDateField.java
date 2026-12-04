package ma.dentalPro.ui.view.palette.fields;

import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import ma.dentalPro.ui.view.palette.Theme;

/** Champ de date français associé à un calendrier popup. */
public final class CustomDateField extends JPanel {
    public static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu", Locale.FRENCH);

    private final CustomTextField field = new CustomTextField("JJ/MM/AAAA");
    private final JPopupMenu popup = new JPopupMenu();
    private YearMonth displayedMonth = YearMonth.now();
    private LocalDate minimumDate;
    private LocalDate maximumDate;

    public CustomDateField() {
        setLayout(new javax.swing.OverlayLayout(this));
        setOpaque(false);
        setPreferredSize(new Dimension(360, Theme.FIELD_HEIGHT));
        setMinimumSize(new Dimension(240, Theme.FIELD_HEIGHT));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.FIELD_HEIGHT));

        Theme.style(field);
        field.setToolTipText("Saisissez une date au format JJ/MM/AAAA ou utilisez le calendrier");
        // La marge droite réserve une zone exclusive au bouton calendrier superposé.
        field.setBorder(new EmptyBorder(5, 16, 5, 58));
        field.setHorizontalAlignment(CustomTextField.LEFT);
        field.setAlignmentX(Component.CENTER_ALIGNMENT);
        field.setAlignmentY(Component.CENTER_ALIGNMENT);

        var calendarButton = new JButton(Theme.symbol(Theme.Symbol.CALENDAR, 19, Theme.PRIMARY));
        calendarButton.setToolTipText("Choisir une date");
        calendarButton.setPreferredSize(new Dimension(42, 42));
        calendarButton.setMinimumSize(new Dimension(42, 42));
        calendarButton.setMaximumSize(new Dimension(42, 42));
        calendarButton.setAlignmentX(0.98f);
        calendarButton.setAlignmentY(Component.CENTER_ALIGNMENT);
        calendarButton.setOpaque(false);
        calendarButton.setContentAreaFilled(false);
        calendarButton.setBorderPainted(false);
        calendarButton.setFocusPainted(false);
        calendarButton.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        calendarButton.addActionListener(event -> showCalendar());

        add(calendarButton);
        add(field);
        setComponentZOrder(calendarButton, 0);
    }

    /** Retourne la date saisie ou {@code null} lorsque le champ est vide. */
    public LocalDate getDate() {
        var text = field.getText().trim();
        if (text.isEmpty()) return null;
        try {
            var date = LocalDate.parse(text, DISPLAY_FORMAT);
            validateRange(date);
            return date;
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("La date doit respecter le format JJ/MM/AAAA", exception);
        }
    }

    /** Affiche une date avec le format français JJ/MM/AAAA. */
    public void setDate(LocalDate date) {
        if (date != null) validateRange(date);
        field.setText(date == null ? "" : DISPLAY_FORMAT.format(date));
        if (date != null) displayedMonth = YearMonth.from(date);
    }

    public void setDateRange(LocalDate minimum, LocalDate maximum) {
        if (minimum != null && maximum != null && minimum.isAfter(maximum)) {
            throw new IllegalArgumentException("La date minimale doit précéder la date maximale");
        }
        minimumDate = minimum;
        maximumDate = maximum;
    }

    public CustomTextField getField() { return field; }

    public void setEditable(boolean editable) {
        field.setEditable(editable);
        setEnabled(editable);
    }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (field != null) field.setEnabled(enabled);
        for (var component : getComponents()) component.setEnabled(enabled);
    }

    private void showCalendar() {
        if (!isEnabled()) return;
        try {
            var selected = getDate();
            displayedMonth = YearMonth.from(selected == null ? LocalDate.now() : selected);
        } catch (IllegalArgumentException ignored) {
            displayedMonth = YearMonth.now();
        }
        rebuildCalendar();
        popup.show(this, 0, getHeight());
    }

    private void rebuildCalendar() {
        popup.removeAll();
        popup.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        popup.add(buildCalendarPanel());
        popup.revalidate();
        popup.repaint();
    }

    private JPanel buildCalendarPanel() {
        var calendar = new JPanel(new BorderLayout(Theme.SPACE_XS, Theme.SPACE_XS));
        calendar.setBackground(Theme.SURFACE);
        calendar.setBorder(new EmptyBorder(Theme.SPACE_SM, Theme.SPACE_SM,
                Theme.SPACE_SM, Theme.SPACE_SM));

        var header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        var previous = calendarButton(Theme.Symbol.PREVIOUS, "Mois précédent");
        var next = calendarButton(Theme.Symbol.NEXT, "Mois suivant");
        var month = new JLabel(monthLabel(), SwingConstants.CENTER);
        month.setFont(Theme.font(java.awt.Font.BOLD, 15));
        month.setForeground(Theme.TEXT);
        previous.addActionListener(event -> { displayedMonth = displayedMonth.minusMonths(1); rebuildCalendar(); });
        next.addActionListener(event -> { displayedMonth = displayedMonth.plusMonths(1); rebuildCalendar(); });
        header.add(previous, BorderLayout.WEST);
        header.add(month, BorderLayout.CENTER);
        header.add(next, BorderLayout.EAST);
        calendar.add(header, BorderLayout.NORTH);

        var grid = new JPanel(new GridLayout(0, 7, 3, 3));
        grid.setOpaque(false);
        for (var day : new DayOfWeek[]{DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
                DayOfWeek.SATURDAY, DayOfWeek.SUNDAY}) {
            var label = new JLabel(day.getDisplayName(TextStyle.SHORT, Locale.FRENCH), SwingConstants.CENTER);
            label.setFont(Theme.font(java.awt.Font.BOLD, 12));
            label.setForeground(Theme.TEXT_MUTED);
            grid.add(label);
        }
        int leadingBlanks = displayedMonth.atDay(1).getDayOfWeek().getValue() - 1;
        for (int index = 0; index < leadingBlanks; index++) grid.add(new JLabel());
        for (int day = 1; day <= displayedMonth.lengthOfMonth(); day++) {
            grid.add(dayButton(displayedMonth.atDay(day)));
        }
        calendar.add(grid, BorderLayout.CENTER);

        var footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        var today = new JButton("Aujourd’hui");
        today.setFont(Theme.font(java.awt.Font.BOLD, 12));
        today.setForeground(Theme.PRIMARY);
        today.setContentAreaFilled(false);
        today.setBorderPainted(false);
        today.setEnabled(isInRange(LocalDate.now()));
        today.addActionListener(event -> select(LocalDate.now()));
        footer.add(today);
        calendar.add(footer, BorderLayout.SOUTH);
        return calendar;
    }

    private JButton dayButton(LocalDate date) {
        var button = new JButton(Integer.toString(date.getDayOfMonth()));
        button.setFont(Theme.font(java.awt.Font.PLAIN, 12));
        button.setPreferredSize(new Dimension(34, 30));
        button.setFocusPainted(false);
        button.setEnabled(isInRange(date));
        boolean selected = false;
        try { selected = date.equals(getDate()); } catch (IllegalArgumentException ignored) { }
        button.setForeground(selected ? Theme.SURFACE : Theme.TEXT);
        button.setBackground(selected ? Theme.PRIMARY : Theme.SURFACE);
        button.setOpaque(selected);
        button.setContentAreaFilled(selected);
        button.setBorder(selected ? BorderFactory.createLineBorder(Theme.PRIMARY)
                : BorderFactory.createEmptyBorder(1, 1, 1, 1));
        button.addActionListener(event -> select(date));
        return button;
    }

    private JButton calendarButton(Theme.Symbol symbol, String tooltip) {
        var button = new JButton(Theme.symbol(symbol, 16, Theme.PRIMARY));
        button.setToolTipText(tooltip);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        return button;
    }

    private void select(LocalDate date) {
        setDate(date);
        popup.setVisible(false);
    }

    private String monthLabel() {
        var month = displayedMonth.getMonth().getDisplayName(TextStyle.FULL, Locale.FRENCH);
        return Character.toUpperCase(month.charAt(0)) + month.substring(1) + " " + displayedMonth.getYear();
    }

    private boolean isInRange(LocalDate date) {
        return (minimumDate == null || !date.isBefore(minimumDate))
                && (maximumDate == null || !date.isAfter(maximumDate));
    }

    private void validateRange(LocalDate date) {
        if (!isInRange(date)) {
            throw new IllegalArgumentException("La date sélectionnée est hors de la période autorisée");
        }
    }
}
