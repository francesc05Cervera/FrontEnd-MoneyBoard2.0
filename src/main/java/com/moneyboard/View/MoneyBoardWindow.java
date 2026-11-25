package com.moneyboard.View;

import com.moneyboard.API.APIClient.ResponseException;
import com.moneyboard.API.SessionExpiredException;
import com.moneyboard.API.SezioneAPI;
import com.moneyboard.API.TransazioneAPI;
import com.moneyboard.API.UtenteAPI;
import com.moneyboard.Model.SezioneRisparmio;
import com.moneyboard.Model.Transazione;
import com.moneyboard.Model.UserSession;
import com.moneyboard.Style.Style;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Toolkit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.text.JTextComponent;

public final class MoneyBoardWindow extends JFrame {
    private final UtenteAPI users;
    private final SezioneAPI sections;
    private final TransazioneAPI movements;
    private final JButton logout = Style.secondary("Esci", () -> {
        UserSession.getInstance().clear();
        login("", "");
    });
    private JScrollPane screen;
    private boolean busy;

    public MoneyBoardWindow() {
        this(new UtenteAPI(), new SezioneAPI(), new TransazioneAPI());
    }

    MoneyBoardWindow(UtenteAPI users, SezioneAPI sections, TransazioneAPI movements) {
        super("MoneyBoard 2.0");
        this.users = users;
        this.sections = sections;
        this.movements = movements;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(600, 400));
        setSize(1100, 760);
        setLocationRelativeTo(null);
        if (Toolkit.getDefaultToolkit().isFrameStateSupported(MAXIMIZED_BOTH)) {
            setExtendedState(MAXIMIZED_BOTH);
        } else {
            setBounds(getGraphicsConfiguration().getBounds());
        }

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(Style.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Style.BORDER),
                BorderFactory.createEmptyBorder(10, 24, 10, 24)));
        JPanel brand = new JPanel(new BorderLayout(10, 0));
        brand.setOpaque(false);
        JLabel mark = Style.label("M", Style.MEDIUM.deriveFont(16f), Style.ON_PRIMARY);
        mark.setHorizontalAlignment(JLabel.CENTER);
        JPanel markPanel = Style.surface(Style.PRIMARY, 0);
        markPanel.setPreferredSize(new Dimension(36, 40));
        markPanel.add(mark);
        brand.add(markPanel, BorderLayout.WEST);
        brand.add(Style.label("MoneyBoard 2.0", Style.REGULAR.deriveFont(Font.BOLD, 19f),
                Style.TEXT), BorderLayout.CENTER);
        header.add(brand, BorderLayout.CENTER);
        header.add(logout, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
        login("", "");
    }

    void login(String email, String message) {
        showEditor(new LogInArea(this, users, email, message), false);
    }

    void register(String email) {
        showEditor(new RegistrazioneArea(this, users, email), false);
    }

    void home() {
        SezioniArea view = new SezioniArea(this, sections);
        show(Style.page(view), true);
        view.load();
    }

    void newSection() {
        showEditor(new CreateSezioneArea(this, sections), true);
    }

    void openSection(SezioneRisparmio section) {
        openSection(section, false);
    }

    void reloadSection(SezioneRisparmio section) {
        openSection(section, true);
    }

    private void openSection(SezioneRisparmio section, boolean refreshBalance) {
        TransazioniArea view = new TransazioniArea(this, sections, movements, section);
        show(Style.page(view), true);
        view.load(refreshBalance);
    }

    void newMovement(SezioneRisparmio section) {
        showEditor(new AddTransazioneArea(this, movements, section), true);
    }

    private void showEditor(EditorPanel editor, boolean authenticated) {
        JScrollPane page = Style.editor(editor);
        show(page, authenticated);
        getRootPane().setDefaultButton(editor.submitButton());
        SwingUtilities.invokeLater(() -> {
            if (screen == page) {
                editor.focusFirstField();
            }
        });
    }

    private void show(JScrollPane page, boolean authenticated) {
        if (screen != null) {
            remove(screen);
        }
        getRootPane().setDefaultButton(null);
        screen = page;
        logout.setVisible(authenticated);
        add(screen, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    <T> void request(JLabel status, String progress, Callable<T> operation,
                     Consumer<T> success, Consumer<Exception> failure) {
        if (busy) {
            return;
        }
        busy = true;
        status(status, progress, false);
        List<Component> controls = new ArrayList<>();
        disableControls(getContentPane(), controls);

        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception {
                return operation.call();
            }

            @Override protected void done() {
                busy = false;
                controls.forEach(control -> control.setEnabled(true));
                status(status, "", false);
                try {
                    success.accept(get());
                } catch (ExecutionException error) {
                    Throwable cause = error.getCause();
                    if (cause instanceof SessionExpiredException) {
                        UserSession.getInstance().clear();
                        login("", "Sessione scaduta. Accedi di nuovo.");
                    } else {
                        failure.accept(cause instanceof Exception exception ? exception : error);
                    }
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    failure.accept(error);
                }
            }
        }.execute();
    }

    private static void disableControls(Component component, List<Component> controls) {
        if (component instanceof AbstractButton || component instanceof JComboBox<?>
                || component instanceof JTextComponent) {
            if (component.isEnabled()) {
                controls.add(component);
                component.setEnabled(false);
            }
        } else if (component instanceof Container container && !(component instanceof javax.swing.JScrollBar)) {
            for (Component child : container.getComponents()) {
                disableControls(child, controls);
            }
        }
    }

    static void status(JLabel label, String message, boolean error) {
        label.setForeground(error ? Style.DANGER : Style.MUTED);
        label.setText(message);
        label.setVisible(!message.isEmpty());
    }

    static boolean rejected(Exception error, int... codes) {
        return error instanceof ResponseException response && Arrays.stream(codes).anyMatch(code -> code == response.status());
    }

    static SezioneRisparmio updatedSection(SezioneRisparmio previous, SezioneRisparmio[] latest) {
        if (latest == null) {
            return null;
        }
        return Arrays.stream(latest).filter(section -> Objects.equals(previous.getId(), section.getId()))
                .findFirst().orElse(null);
    }
}
