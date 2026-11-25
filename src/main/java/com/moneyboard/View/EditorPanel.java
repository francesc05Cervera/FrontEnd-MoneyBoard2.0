package com.moneyboard.View;

import com.moneyboard.Style.Style;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.JTextArea;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicArrowButton;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.text.JTextComponent;

abstract class EditorPanel extends JPanel {
    protected final JLabel feedback = Style.label("", Style.REGULAR, Style.MUTED);
    private final JPanel content = Style.column();
    private final Map<JComponent, JLabel> errors = new LinkedHashMap<>();
    private JButton submit;
    private boolean invalid;

    EditorPanel(String title, String subtitle) {
        super(new BorderLayout());
        setOpaque(false);
        JPanel card = Style.surface(Style.SURFACE, 24);
        card.add(content);
        add(card);
        JLabel heading = Style.heading(title);
        content.add(heading);
        if (!subtitle.isEmpty()) {
            JLabel caption = Style.label(subtitle, Style.REGULAR, Style.MUTED);
            caption.setToolTipText(Style.tooltip(subtitle));
            content.add(Box.createVerticalStrut(4));
            content.add(caption);
        }
        content.add(Box.createVerticalStrut(18));
    }

    protected void field(String title, JComponent input) {
        JLabel label = Style.label(title, Style.MEDIUM, Style.TEXT);
        label.setLabelFor(input);
        JLabel error = Style.label("", Style.REGULAR.deriveFont(13f), Style.DANGER);
        error.setVisible(false);
        errors.put(input, error);
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setFont(Style.REGULAR);
        input.setBackground(Style.FIELD);
        input.setForeground(Style.TEXT);
        input.setBorder(Style.fieldBorder(Style.BORDER));
        input.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent event) {
                updateBorder(input, error);
                input.scrollRectToVisible(new Rectangle(input.getSize()));
            }

            @Override public void focusLost(FocusEvent event) {
                updateBorder(input, error);
            }
        });
        if (input instanceof JTextComponent text) {
            text.setCaretColor(Style.TEXT);
            text.setDisabledTextColor(Style.MUTED);
            text.setSelectionColor(Style.HIGHLIGHT);
            text.setSelectedTextColor(Style.TEXT);
            text.getDocument().addDocumentListener(new DocumentListener() {
                @Override public void insertUpdate(DocumentEvent event) { clearError(); }
                @Override public void removeUpdate(DocumentEvent event) { clearError(); }
                @Override public void changedUpdate(DocumentEvent event) { clearError(); }

                private void clearError() {
                    if (error.isVisible()) {
                        error.setVisible(false);
                        input.getAccessibleContext().setAccessibleDescription(null);
                        updateBorder(input, error);
                    }
                }
            });
        }
        content.add(label);
        content.add(Box.createVerticalStrut(5));
        if (input instanceof JTextArea area) {
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            JScrollPane scroll = new JScrollPane(area, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                    JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            Style.styleScrollBar(scroll.getVerticalScrollBar());
            content.add(scroll);
        } else {
            if (input instanceof JComboBox<?> combo) {
                combo.setMaximumRowCount(4);
                combo.setUI(new BasicComboBoxUI() {
                    @Override protected JButton createArrowButton() {
                        return new BasicArrowButton(SwingConstants.SOUTH, Style.FIELD, Style.FIELD,
                                Style.MUTED, Style.FIELD);
                    }
                });
            }
            content.add(input);
        }
        content.add(error);
        content.add(Box.createVerticalStrut(11));
    }

    protected void actions(String cancelText, Runnable cancel, String submitText, Runnable save) {
        feedback.setVisible(false);
        content.add(feedback);
        content.add(Box.createVerticalStrut(8));
        JPanel actions = new JPanel(new GridLayout(1, 2, 10, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.add(Style.secondary(cancelText, cancel));
        submit = Style.primary(submitText, () -> {
            invalid = false;
            MoneyBoardWindow.status(feedback, "", false);
            save.run();
        });
        actions.add(submit);
        content.add(actions);
    }

    protected void invalid(JComponent input, String message) {
        JLabel error = errors.get(input);
        error.setText(message);
        error.setVisible(true);
        input.getAccessibleContext().setAccessibleDescription(message);
        updateBorder(input, error);
        if (!invalid) {
            input.requestFocusInWindow();
        }
        invalid = true;
    }

    private static void updateBorder(JComponent input, JLabel error) {
        Color color = error.isVisible() ? Style.DANGER : input.hasFocus() ? Style.PRIMARY : Style.BORDER;
        input.setBorder(Style.fieldBorder(color));
    }

    protected boolean isInvalid() {
        return invalid;
    }

    protected static boolean validEmail(String email) {
        int separator = email.indexOf('@');
        return separator > 0 && separator == email.lastIndexOf('@') && separator < email.length() - 1
                && email.codePoints().noneMatch(Character::isWhitespace);
    }

    protected static Double positiveAmount(String raw) {
        String value = raw.strip();
        if (value.matches("[0-9]{1,3}(\\.[0-9]{3})+(,[0-9]{1,2})?")) {
            value = value.replace(".", "");
        }
        if (!value.matches("[0-9]+([,.][0-9]{1,2})?")) {
            return null;
        }
        double amount = Double.parseDouble(value.replace(',', '.'));
        return Double.isFinite(amount) && amount > 0 ? amount : null;
    }

    JButton submitButton() {
        return submit;
    }

    void focusFirstField() {
        errors.keySet().iterator().next().requestFocusInWindow();
    }
}
