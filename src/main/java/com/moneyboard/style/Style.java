package com.moneyboard.Style;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.text.NumberFormat;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JScrollBar;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicScrollBarUI;

public final class Style {
    public static final Color BACKGROUND = new Color(0x111C19);
    public static final Color SURFACE = new Color(0x192823);
    public static final Color FIELD = new Color(0x15231E);
    public static final Color HIGHLIGHT = new Color(0x243C31);
    public static final Color HERO = new Color(0x123E32);
    public static final Color TEXT = new Color(0xEBF5EE);
    public static final Color MUTED = new Color(0xB0C7BB);
    public static final Color BORDER = new Color(0x587367);
    public static final Color PRIMARY = new Color(0x9CE6BD);
    public static final Color ON_PRIMARY = new Color(0x103024);
    public static final Color DANGER = new Color(0xFFB2B5);
    public static final Font REGULAR = new Font("Segoe UI", Font.PLAIN, 15);
    public static final Font MEDIUM = REGULAR.deriveFont(Font.BOLD);
    private static final int PAGE_WIDTH = 1280;

    private Style() {}

    public static void install() {
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Label.font", REGULAR);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("ComboBox.background", FIELD);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("ComboBox.selectionBackground", HIGHLIGHT);
        UIManager.put("ComboBox.selectionForeground", TEXT);
        UIManager.put("ComboBox.disabledBackground", FIELD);
        UIManager.put("ComboBox.disabledForeground", MUTED);
    }

    public static JPanel column() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        return panel;
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text) {
            @Override public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        label.putClientProperty("html.disable", true);
        label.setFont(font);
        label.setForeground(color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    public static JLabel heading(String text) {
        return label(text, MEDIUM.deriveFont(32f), TEXT);
    }

    public static JPanel surface(Color color, int padding) {
        JPanel panel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                g.setColor(color);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        return panel;
    }

    public static JButton primary(String text, Runnable action) {
        return button(text, PRIMARY, ON_PRIMARY, action);
    }

    public static JButton secondary(String text, Runnable action) {
        return button(text, SURFACE, TEXT, action);
    }

    public static JButton danger(String text, Runnable action) {
        return button(text, SURFACE, DANGER, action);
    }

    public static JButton tile(Runnable action) {
        return button("", SURFACE, TEXT, action);
    }

    private static JButton button(String text, Color fill, Color ink, Runnable action) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = smooth(graphics);
                ButtonModel model = getModel();
                boolean raised = isEnabled() && (model.isRollover() || model.isPressed());
                Color background = isEnabled() ? fill : HIGHLIGHT;
                if (raised) {
                    background = fill == PRIMARY ? PRIMARY.brighter() : HIGHLIGHT;
                }
                g.setColor(background);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g.setColor(hasFocus() || raised ? (fill == PRIMARY ? ON_PRIMARY : PRIMARY) : BORDER);
                g.setStroke(new BasicStroke(hasFocus() ? 2f : 1f));
                g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setFont(MEDIUM);
        button.setForeground(ink);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        button.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent event) {
                button.scrollRectToVisible(new Rectangle(button.getSize()));
            }
        });
        button.addActionListener(event -> action.run());
        return button;
    }

    public static Border fieldBorder(Color color) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 1, true),
                BorderFactory.createEmptyBorder(9, 10, 9, 10));
    }

    public static JScrollPane page(JComponent content) {
        return scroll(content, PAGE_WIDTH, false);
    }

    public static JScrollPane editor(JComponent content) {
        return scroll(content, 500, true);
    }

    private static JScrollPane scroll(JComponent content, int maxWidth, boolean centerVertically) {
        ViewportContent viewport = new ViewportContent(content, maxWidth, centerVertically);
        JScrollPane scroll = new JScrollPane(viewport, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(BACKGROUND);
        styleScrollBar(scroll.getVerticalScrollBar());
        return scroll;
    }

    public static void styleScrollBar(JScrollBar bar) {
        bar.setUnitIncrement(18);
        bar.setUI(new BasicScrollBarUI() {
            @Override protected void paintTrack(Graphics graphics, JComponent component, Rectangle bounds) {
                graphics.setColor(BACKGROUND);
                graphics.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }

            @Override protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
                if (!bounds.isEmpty() && component.isEnabled()) {
                    Graphics2D g = smooth(graphics);
                    g.setColor(isThumbRollover() ? MUTED : BORDER);
                    g.fillRoundRect(bounds.x + 3, bounds.y + 2, bounds.width - 6, bounds.height - 4, 8, 8);
                    g.dispose();
                }
            }

            @Override protected JButton createDecreaseButton(int orientation) {
                return hiddenArrow();
            }

            @Override protected JButton createIncreaseButton(int orientation) {
                return hiddenArrow();
            }

            private JButton hiddenArrow() {
                JButton button = new JButton();
                button.setPreferredSize(new Dimension());
                button.setFocusable(false);
                return button;
            }
        });
        bar.setPreferredSize(new Dimension(13, 13));
    }

    public static String money(Number value) {
        if (value == null || !Double.isFinite(value.doubleValue())) {
            return "—";
        }
        return NumberFormat.getCurrencyInstance(Locale.ITALY).format(value);
    }

    public static String tooltip(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return "<html><div style='width: 280px'>"
                + text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>")
                + "</div></html>";
    }

    private static Graphics2D smooth(Graphics source) {
        Graphics2D graphics = (Graphics2D) source.create();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return graphics;
    }

    private static class ViewportContent extends JPanel implements Scrollable {
        private final JComponent content;
        private final int maxWidth;
        private final boolean centerVertically;

        ViewportContent(JComponent content, int maxWidth, boolean centerVertically) {
            super(null);
            this.content = content;
            this.maxWidth = maxWidth;
            this.centerVertically = centerVertically;
            setBorder(BorderFactory.createEmptyBorder(24, 24, 26, 24));
            add(content);
        }

        @Override
        public Dimension getPreferredSize() {
            var insets = getInsets();
            return new Dimension(maxWidth + insets.left + insets.right,
                    content.getPreferredSize().height + insets.top + insets.bottom);
        }

        @Override
        public void doLayout() {
            var insets = getInsets();
            int height = content.getPreferredSize().height;
            int width = Math.min(maxWidth, getWidth() - insets.left - insets.right);
            int spareHeight = getHeight() - insets.top - insets.bottom - height;
            int y = insets.top + (centerVertically ? Math.max(0, spareHeight / 2) : 0);
            content.setBounds((getWidth() - width) / 2, y, Math.max(0, width), height);
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle area, int axis, int direction) { return 18; }
        @Override public int getScrollableBlockIncrement(Rectangle area, int axis, int direction) {
            return Math.max(18, (axis == SwingConstants.VERTICAL ? area.height : area.width) - 18);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() >= getPreferredSize().height;
        }
    }
}
