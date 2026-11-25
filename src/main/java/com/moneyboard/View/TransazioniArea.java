package com.moneyboard.View;

import com.moneyboard.API.SezioneAPI;
import com.moneyboard.API.TransazioneAPI;
import com.moneyboard.Model.DeleteSezioneRequest;
import com.moneyboard.Model.SezioneRisparmio;
import com.moneyboard.Model.Transazione;
import com.moneyboard.Style.Style;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

final class TransazioniArea extends JPanel {
    private final MoneyBoardWindow window;
    private final SezioneAPI sections;
    private final TransazioneAPI api;
    private SezioneRisparmio section;
    private final JLabel balance = Style.label("", Style.REGULAR, Style.MUTED);
    private final JLabel feedback = Style.label("", Style.REGULAR, Style.MUTED);
    private final JPanel list = Style.column();
    private final JPanel confirmation = Style.surface(Style.SURFACE, 16);
    private final JLabel confirmationFeedback = Style.label("", Style.REGULAR, Style.DANGER);
    private final JButton addMovement;
    private final JButton deleteSection;
    private boolean hasMovements;

    TransazioniArea(MoneyBoardWindow window, SezioneAPI sections, TransazioneAPI api, SezioneRisparmio section) {
        super(new BorderLayout());
        this.window = window;
        this.sections = sections;
        this.api = api;
        this.section = section;
        setOpaque(false);
        JPanel body = Style.column();
        add(body);

        JPanel navigation = new JPanel(new BorderLayout());
        navigation.setOpaque(false);
        navigation.setAlignmentX(Component.LEFT_ALIGNMENT);
        navigation.add(Style.secondary("‹ Tutte le sezioni", window::home), BorderLayout.WEST);
        navigation.add(Style.secondary("Aggiorna", () -> load(true)), BorderLayout.EAST);
        body.add(navigation);
        body.add(Box.createVerticalStrut(16));
        JPanel header = new JPanel(new BorderLayout(14, 0));
        header.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.setOpaque(false);
        JPanel title = Style.column();
        JLabel name = Style.heading(section.getNome());
        name.setToolTipText(Style.tooltip(section.getNome()));
        title.add(name);
        title.add(Box.createVerticalStrut(4));
        title.add(balance);
        updateBalance();
        header.add(title);
        addMovement = Style.primary("+ Aggiungi movimento", () -> window.newMovement(this.section));
        JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        headerActions.setOpaque(false);
        headerActions.add(addMovement);
        header.add(headerActions, BorderLayout.EAST);
        body.add(header);
        body.add(Box.createVerticalStrut(17));
        body.add(feedback);

        confirmation.setVisible(false);
        body.add(confirmation);
        JPanel card = Style.surface(Style.SURFACE, 17);
        card.add(list);
        body.add(card);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 10));
        footer.setOpaque(false);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        deleteSection = Style.danger("Elimina sezione", this::confirmSection);
        footer.add(deleteSection);
        body.add(footer);
        updateActions(false);
    }

    void load(boolean refreshBalance) {
        confirmation.setVisible(false);
        if (section.getId() == null) {
            MoneyBoardWindow.status(feedback, "Sezione non disponibile. Torna alla home.", true);
            return;
        }
        window.request(feedback, "Caricamento movimenti…", () -> {
            SezioneRisparmio current = refreshBalance
                    ? MoneyBoardWindow.updatedSection(section, sections.getSezioni()) : section;
            if (current == null) {
                return new Detail(null, null);
            }
            return new Detail(current, api.getBySezioneId(current.getId()));
        }, result -> {
            if (result.section() == null) {
                list.removeAll();
                updateActions(false);
                MoneyBoardWindow.status(feedback, "Sezione non disponibile. Torna alla home.", true);
                return;
            }
            section = result.section();
            updateBalance();
            render(result.movements());
            updateActions(true);
        }, error -> MoneyBoardWindow.status(feedback, "Movimenti non disponibili. Premi Aggiorna.", true));
    }

    private void render(Transazione[] movements) {
        list.removeAll();
        list.add(Style.label("Movimenti", Style.MEDIUM.deriveFont(21f), Style.TEXT));
        list.add(Box.createVerticalStrut(8));
        hasMovements = movements != null && movements.length > 0;
        if (!hasMovements) {
            list.add(Style.label("Nessun movimento registrato.", Style.REGULAR, Style.MUTED));
        } else {
            Arrays.stream(movements)
                    .sorted(Comparator.comparing(Transazione::getData,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .map(this::movementRow)
                    .forEach(list::add);
        }
        revalidate();
        repaint();
    }

    private JPanel movementRow(Transazione movement) {
        JPanel row = new JPanel(new BorderLayout(14, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Style.HIGHLIGHT),
                BorderFactory.createEmptyBorder(8, 0, 8, 0)));
        boolean income = Boolean.TRUE.equals(movement.getIsEntrata());
        JPanel details = Style.column();
        JLabel title = Style.label(movement.getTitolo(), Style.MEDIUM, Style.TEXT);
        title.setToolTipText(Style.tooltip(movement.getTitolo()));
        details.add(title);
        details.add(Style.label((income ? "Entrata" : "Uscita") + " · " + displayDate(movement.getData()),
                Style.REGULAR.deriveFont(13f), Style.MUTED));
        String description = movement.getDescrizione();
        if (description != null && !description.isBlank()) {
            JLabel caption = Style.label(description.replace('\n', ' '),
                    Style.REGULAR.deriveFont(13f), Style.MUTED);
            caption.setToolTipText(Style.tooltip(description));
            details.add(caption);
        }
        row.add(details);

        JPanel actions = new JPanel(new BorderLayout(12, 0));
        actions.setOpaque(false);
        Double value = movement.getImporto();
        String amount = value == null || !Double.isFinite(value)
                ? "—" : (income ? "+" : "−") + Style.money(Math.abs(value));
        JLabel amountLabel = Style.label(amount, Style.MEDIUM, income ? Style.PRIMARY : Style.TEXT);
        amountLabel.setHorizontalAlignment(JLabel.RIGHT);
        actions.add(amountLabel, BorderLayout.CENTER);
        JButton remove = Style.danger("Elimina", () -> confirm("Eliminare il movimento?", movement.getTitolo(),
                () -> removeMovement(movement)));
        remove.getAccessibleContext().setAccessibleName("Elimina " + movement.getTitolo());
        remove.setEnabled(movement.getId() != null);
        actions.add(remove, BorderLayout.EAST);
        row.add(actions, BorderLayout.EAST);
        return row;
    }

    private void confirmSection() {
        if (hasMovements) {
            MoneyBoardWindow.status(feedback, "Elimina prima i movimenti della sezione.", true);
            reveal(feedback);
        } else {
            confirm("Eliminare la sezione?", section.getNome(), this::removeSection);
        }
    }

    private void confirm(String question, String name, Runnable remove) {
        confirmation.removeAll();
        JPanel body = Style.column();
        body.add(Style.label(question, Style.MEDIUM.deriveFont(18f), Style.TEXT));
        JLabel subject = Style.label(name, Style.REGULAR, Style.MUTED);
        subject.setToolTipText(Style.tooltip(name));
        body.add(subject);
        MoneyBoardWindow.status(confirmationFeedback, "", false);
        body.add(confirmationFeedback);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton cancel = Style.secondary("Annulla", () -> confirmation.setVisible(false));
        actions.add(cancel);
        actions.add(Style.danger("Elimina", remove));
        body.add(Box.createVerticalStrut(8));
        body.add(actions);
        confirmation.add(body);
        confirmation.setVisible(true);
        reveal(confirmation);
        cancel.requestFocusInWindow();
    }

    private void removeSection() {
        String name = section.getNome();
        window.request(confirmationFeedback, "Eliminazione in corso…", () -> {
            sections.delete(new DeleteSezioneRequest(name));
            return null;
        }, result -> window.home(),
                error -> deleteFailed(error, "Sezione non eliminata. Controlla i movimenti."));
    }

    private void removeMovement(Transazione movement) {
        window.request(confirmationFeedback, "Eliminazione in corso…", () -> {
            api.deleteById(movement.getId());
            return null;
        }, result -> load(true),
                error -> deleteFailed(error, "Movimento non eliminato. Controlla il saldo."));
    }

    private void deleteFailed(Exception error, String rejected) {
        MoneyBoardWindow.status(confirmationFeedback, MoneyBoardWindow.rejected(error, 400, 404, 409)
                ? rejected : "Eliminazione non confermata. Aggiorna i movimenti.", true);
    }

    private void updateBalance() {
        balance.setText("Saldo " + Style.money(section.getSaldo()) + "  ·  Obiettivo " + Style.money(section.getObiettivo()));
    }

    private void updateActions(boolean available) {
        addMovement.setEnabled(available);
        deleteSection.setEnabled(available);
    }

    private static void reveal(JComponent component) {
        SwingUtilities.invokeLater(() -> component.scrollRectToVisible(new Rectangle(component.getSize())));
    }

    private static String displayDate(String date) {
        if (date == null || date.isBlank()) {
            return "—";
        }
        try {
            return LocalDate.parse(date).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALY));
        } catch (DateTimeParseException error) {
            return date;
        }
    }

    private record Detail(SezioneRisparmio section, Transazione[] movements) {}
}
