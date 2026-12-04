package ma.dentalPro.ui.view.palette;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.enums.Sexe;
import ma.dentalPro.ui.view.palette.combos.CustomEnumComboBox;
import ma.dentalPro.ui.view.palette.fields.CustomDateField;
import ma.dentalPro.ui.view.palette.fields.CustomPasswordField;
import ma.dentalPro.ui.view.palette.fields.CustomTextField;
import ma.dentalPro.ui.view.palette.icons.ToothLogoIcon;
import ma.dentalPro.ui.view.palette.utils.ImageTools;

/** Design system commun à toutes les vues Swing de DentalPro. */
public class Theme {

    private static final String OPTIMA = "Optima";
    private static final String FALLBACK_FONT = Font.SANS_SERIF;
    private static String preferredFontFamily = OPTIMA;

    public static Color PRIMARY = new Color(11, 47, 89);
    public static Color PRIMARY_HOVER = new Color(17, 69, 119);
    public static Color ACCENT = new Color(0, 172, 169);
    public static Color ACCENT_SOFT = new Color(221, 247, 246);
    public static Color BACKGROUND = new Color(241, 247, 250);
    public static Color SURFACE = Color.WHITE;
    public static Color TEXT = new Color(24, 44, 62);
    public static Color TEXT_MUTED = new Color(102, 119, 132);
    public static Color FIELD_BACKGROUND = new Color(247, 250, 252);
    public static Color BORDER = new Color(200, 218, 228);
    public static Color ERROR = new Color(207, 75, 82);
    public static Color SUCCESS = new Color(32, 145, 102);
    public static Color WARNING = new Color(222, 151, 47);
    public static Color SIDEBAR = new Color(8, 36, 69);
    public static Color SIDEBAR_HOVER = new Color(18, 65, 105);
    /** Couleurs indépendantes de SURFACE afin de rester lisibles dans tous les thèmes. */
    public static Color SIDEBAR_TEXT = Color.WHITE;
    public static Color SIDEBAR_TEXT_MUTED = new Color(174, 202, 224);

    public static final int SPACE_XS = 6;
    public static final int SPACE_SM = 12;
    public static final int SPACE_MD = 20;
    public static final int SPACE_LG = 32;
    public static final int FIELD_HEIGHT = 54;

    private static final String LUCIDE_ICON_ROOT = "/assets/icons/lucide/";
    private static final String AUTH_IMAGE_ROOT = "/assets/images/auth";
    private static final String AVATAR_SHEET = "/assets/images/avatars/role-avatars.png";
    private static final String PATIENT_IMAGE_ROOT = "/assets/images/patient";

    /** Symboles communs aux boutons, titres et zones de navigation. */
    public enum Symbol {
        LOGO("sparkles"), PATIENT("user-round"), ADD("plus"), EDIT("pencil"),
        DELETE("trash"), DETAILS("eye"), DOSSIER("folder-open"),
        ANTECEDENT("activity"), SEARCH("search"), REFRESH("refresh-cw"),
        BACK("arrow-left"), NEXT("chevron-right"), PREVIOUS("chevron-left"),
        ABOUT("info"), SETTINGS("settings"), LOGOUT("log-out"),
        DATABASE("database"), CLOCK("clock"), SAVE("save"), CANCEL_ACTION("x"),
        HOME("building"), ID_CARD("id-card"), CALENDAR("calendar-days"),
        PHONE("phone"), EMAIL("mail"), ADDRESS("map-pin"),
        WORK("briefcase-business"), BLOOD("droplet"), INSURANCE("shield-check"),
        EMERGENCY("triangle-exclamation-point"), SEX("users"),
        APPOINTMENT("calendar-clock"), CONSULTATION("stethoscope"),
        PRESCRIPTION("pill"), CERTIFICATE("file-badge"), FINANCE("wallet-cards"),
        PROFILE("circle-user-round"), PASSWORD("lock-keyhole"),
        LOGIN("log-in"), CANCEL_CIRCLE("circle-x"), MINIMIZE("minus"),
        MAXIMIZE("maximize"), RESTORE("minimize"), EXIT("power"),
        CHEVRON_DOWN("chevron-down");

        private final String resourceName;
        Symbol(String resourceName) { this.resourceName = resourceName; }
    }

    public enum Icon {
        USER(Symbol.PATIENT), LOCK(Symbol.PASSWORD),
        SIGN_IN(Symbol.LOGIN), CANCEL(Symbol.CANCEL_CIRCLE);

        private final Symbol symbol;

        Icon(Symbol symbol) {
            this.symbol = symbol;
        }
    }

    private static final Map<LucideIconKey, ImageIcon> LUCIDE_ICON_CACHE =
            new ConcurrentHashMap<>();
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    protected Theme() {
    }

    public static void install() {
        UIManager.put("Label.font", font(Font.PLAIN, 15));
        UIManager.put("Button.font", font(Font.BOLD, 15));
        UIManager.put("TextField.font", font(Font.PLAIN, 16));
        UIManager.put("PasswordField.font", font(Font.PLAIN, 16));
        UIManager.put("ToolTip.font", font(Font.PLAIN, 13));
        UIManager.put("Panel.background", SURFACE);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Table.background", SURFACE);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("TableHeader.background", ACCENT_SOFT);
        UIManager.put("TableHeader.foreground", TEXT);
        UIManager.put("TabbedPane.background", SURFACE);
        UIManager.put("TabbedPane.foreground", TEXT);
        UIManager.put("TextField.background", FIELD_BACKGROUND);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("ComboBox.background", FIELD_BACKGROUND);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("ScrollPane.background", BACKGROUND);
    }

    public static Font font(int style, float size) {
        return new Font(resolveFontFamily(), style, Math.round(size));
    }

    /** Définit la police globale utilisée lors de la construction des composants. */
    public static void setPreferredFontFamily(String family) {
        preferredFontFamily = family == null || family.isBlank() ? OPTIMA : family.trim();
        install();
    }

    public static String getPreferredFontFamily() {
        return preferredFontFamily;
    }

    public static Font titleFont() {
        return font(Font.BOLD, 32);
    }

    public static Font subtitleFont() {
        return font(Font.PLAIN, 16);
    }

    public static Font fieldFont() {
        return font(Font.PLAIN, 17);
    }

    public static Font errorFont() {
        return font(Font.BOLD, 13);
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "Non renseigné" : DATE_FORMAT.format(date);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "Non renseigné" : DATE_TIME_FORMAT.format(dateTime);
    }

    public static ImageIcon icon(Icon icon, int size) {
        return lucideIcon(icon.symbol, size, PRIMARY);
    }

    public static ImageIcon loginHero(int width, int height) {
        return ImageTools.loadIcon(AUTH_IMAGE_ROOT + "/login-hero.png", width, height);
    }

    public static ImageIcon patientFormHeader(int width, int height) {
        return ImageTools.loadIcon(PATIENT_IMAGE_ROOT + "/patient-form-header.png", width, height);
    }

    /** Retourne l'avatar correspondant au rôle et au sexe de la session. */
    public static ImageIcon avatar(RoleType role, Sexe sexe, int size) {
        var column = role == RoleType.MEDECIN ? 0 : role == RoleType.SECRETAIRE ? 1 : 2;
        var row = sexe == Sexe.Femme ? 1 : 0;
        return ImageTools.loadSpriteCell(AVATAR_SHEET, 3, 2, column, row, size, size);
    }

    public static javax.swing.Icon symbol(Symbol symbol, int size, Color color) {
        return lucideIcon(symbol, size, color);
    }

    public static javax.swing.Icon logo(int size) { return new ToothLogoIcon(size); }

    public static JButton actionButton(String text, Symbol symbol, boolean primary) {
        var button = new JButton(text, symbol(symbol, 20, primary ? SURFACE : PRIMARY));
        button.setFont(font(Font.BOLD, 14));
        button.setForeground(primary ? SURFACE : PRIMARY);
        button.setBackground(primary ? PRIMARY : SURFACE);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(true);
        button.setFocusPainted(false);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.setIconTextGap(SPACE_SM);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(primary ? PRIMARY : BORDER),
                new EmptyBorder(9, 14, 9, 14)));
        return button;
    }

    public static void style(CustomTextField field) {
        field.setFont(fieldFont());
        field.setGainFont(fieldFont().deriveFont(Font.BOLD));
        field.setLostFont(font(Font.ITALIC, 15));
        field.setGainColor(TEXT);
        field.setLostColor(TEXT_MUTED);
        field.setBackgroundColor(FIELD_BACKGROUND);
        field.setBorderColor(BORDER);
        field.setArcWeight(18);
        configureFieldSize(field);
    }

    public static void style(CustomPasswordField field) {
        field.setFont(fieldFont());
        field.setGainFont(fieldFont().deriveFont(Font.BOLD));
        field.setLostFont(font(Font.ITALIC, 15));
        field.setGainColor(TEXT);
        field.setLostColor(TEXT_MUTED);
        field.setBackgroundColor(FIELD_BACKGROUND);
        field.setBorderColor(BORDER);
        field.setArc(18, 18);
        configureFieldSize(field);
    }

    public static void showFieldError(CustomTextField field, boolean hasError) {
        field.setBorderColor(hasError ? ERROR : BORDER);
        field.repaint();
    }

    public static void showFieldError(CustomPasswordField field, boolean hasError) {
        field.setBorderColor(hasError ? ERROR : BORDER);
        field.repaint();
    }

    public static void showFieldError(CustomDateField field, boolean hasError) {
        showFieldError(field.getField(), hasError);
    }

    public static void showFieldError(CustomEnumComboBox<?> field, boolean hasError) {
        field.setBorderColor(hasError ? ERROR : BORDER);
        field.repaint();
    }

    public static JButton primaryButton(String text, Icon icon) {
        var button = baseButton(text, icon, SURFACE);
        button.setForeground(SURFACE);
        button.setBackground(PRIMARY);
        return button;
    }

    public static JButton secondaryButton(String text, Icon icon) {
        var button = baseButton(text, icon, PRIMARY);
        button.setForeground(PRIMARY);
        button.setBackground(ACCENT_SOFT);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(10, 18, 10, 18)
        ));
        return button;
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(SPACE_LG, SPACE_LG, SPACE_LG, SPACE_LG)
        );
    }

    private static JButton baseButton(String text, Icon icon, Color iconColor) {
        var button = new JButton(text, lucideIcon(icon.symbol, 26, iconColor));
        button.setFont(font(Font.BOLD, 16));
        button.setPreferredSize(new Dimension(176, 48));
        button.setMinimumSize(new Dimension(150, 48));
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.setIconTextGap(SPACE_SM);
        button.setBorder(new EmptyBorder(10, 18, 10, 18));
        return button;
    }

    private static void configureFieldSize(JComponent field) {
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, FIELD_HEIGHT));
        field.setPreferredSize(new Dimension(360, FIELD_HEIGHT));
    }

    private static String resolveFontFamily() {
        for (var family : GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames()) {
            if (preferredFontFamily.equalsIgnoreCase(family)) {
                return family;
            }
        }
        return FALLBACK_FONT;
    }

    private static ImageIcon lucideIcon(Symbol symbol, int size, Color color) {
        var key = new LucideIconKey(symbol, size, color.getRGB());
        return LUCIDE_ICON_CACHE.computeIfAbsent(key, ignored -> createLucideIcon(symbol, size, color));
    }

    private static ImageIcon createLucideIcon(Symbol symbol, int size, Color color) {
        var path = LUCIDE_ICON_ROOT + symbol.resourceName + ".png";
        try (var input = Theme.class.getResourceAsStream(path)) {
            if (input == null) {
                throw new IllegalStateException("Icône Lucide introuvable : " + path);
            }
            var source = ImageIO.read(input);
            var tinted = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            var graphics = tinted.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(source, 0, 0, size, size, null);
            graphics.setComposite(AlphaComposite.SrcIn);
            graphics.setColor(color);
            graphics.fillRect(0, 0, size, size);
            graphics.dispose();
            return new ImageIcon(tinted);
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Impossible de charger l'icône Lucide " + path, exception);
        }
    }

    private record LucideIconKey(Symbol symbol, int size, int colorRgb) { }
}
