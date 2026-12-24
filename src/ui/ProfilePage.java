package ui;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Map;

/** A screen that shows the details of the signed-in account as "label: value" lines. */
public abstract class ProfilePage extends Page {
    private final JPanel card = new JPanel(new GridBagLayout());

    protected ProfilePage(String help) {
        super("My profile", help);
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(12, 18, 12, 18)));
        JPanel top = new JPanel(new BorderLayout());
        top.add(card, BorderLayout.NORTH);
        add(top, BorderLayout.CENTER);
    }

    /** The lines to show, such as Name and Email. */
    protected abstract Map<String, String> details();

    @Override
    public void refresh() {
        card.removeAll();
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(8, 0, 8, 30);
        for (Map.Entry<String, String> line : details().entrySet()) {
            c.gridx = 0; c.weightx = 0;
            card.add(Theme.label(line.getKey(), 13, false, Theme.MUTED), c);
            c.gridx = 1; c.weightx = 1;
            card.add(Theme.label(line.getValue().isBlank() ? "Not given" : line.getValue(), 14, true, Color.BLACK), c);
        }
        card.revalidate();
        card.repaint();
    }
}
