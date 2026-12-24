package ui;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Locale;

/** The colours, fonts and button styles shared by every screen. */
public final class Theme {
    public static final Color PRIMARY = new Color(0x1F6F5C);
    public static final Color BACKGROUND = new Color(0xF5F7F6);
    public static final Color BORDER = new Color(0xDDE3E0);
    public static final Color MUTED = new Color(0x5F6B66);
    public static final Color GREEN = new Color(0x1B7A43);
    public static final Color RED = new Color(0xB3261E);
    public static final Color ORANGE = new Color(0xA85B00);

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH);

    private Theme() { }

    public static void install() {
        FlatLightLaf.setup();
        UIManager.put("Component.arc", 8);
        UIManager.put("Button.arc", 8);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("Component.accentColor", PRIMARY);
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", BACKGROUND);
        UIManager.put("CheckBox.background", BACKGROUND);
        UIManager.put("Table.selectionBackground", new Color(0xD3E9E1));
        UIManager.put("Table.selectionForeground", Color.BLACK);
        UIManager.put("Table.selectionInactiveBackground", new Color(0xD3E9E1));
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.gridColor", new Color(0xEBEFED));
    }

    public static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size));
        label.setForeground(color);
        return label;
    }

    /** A normal button. */
    public static JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(e -> action.run());
        return button;
    }

    /** The main action of a screen: filled with the main colour. */
    public static JButton primaryButton(String text, Runnable action) {
        JButton button = button(text, action);
        button.setBackground(PRIMARY);
        button.setForeground(Color.WHITE);
        return button;
    }

    /** How a value is written on screen: dates as "5 Jan 2027", IN_PROGRESS as "In progress". */
    public static String display(Object value) {
        if (value == null) return "";
        if (value instanceof Enum<?> e && e.toString().equals(e.name())) return readable(e);
        if (value instanceof LocalDateTime d) return DATE_TIME.format(d);
        if (value instanceof LocalDate d) return DATE.format(d);
        if (value instanceof Date d) return DATE_TIME.format(d.toInstant().atZone(ZoneId.systemDefault()));
        return value.toString();
    }

    private static String readable(Enum<?> value) {
        String text = value.name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    /** Green for finished, orange for waiting, red for refused. */
    public static Color statusColor(Enum<?> value) {
        return switch (value.name()) {
            case "ACCEPTED", "APPROVED", "COMPLETED", "FULFILLED", "ACTIVE", "OPEN", "SENT", "SCHEDULED" -> GREEN;
            case "PENDING", "IN_PROGRESS", "FULL" -> ORANGE;
            case "DECLINED", "REJECTED", "CANCELLED", "FAILED", "INACTIVE" -> RED;
            default -> Color.BLACK;
        };
    }
}
