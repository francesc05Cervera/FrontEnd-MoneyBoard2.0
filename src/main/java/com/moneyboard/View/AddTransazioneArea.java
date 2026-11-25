package com.moneyboard.View;

import com.moneyboard.API.TransazioneAPI;
import com.moneyboard.Model.CreateTransactionRequest;
import com.moneyboard.Model.SezioneRisparmio;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javax.swing.JComboBox;
import javax.swing.JTextArea;
import javax.swing.JTextField;

final class AddTransazioneArea extends EditorPanel {
    private final JTextField title = new JTextField();
    private final JComboBox<String> kind = new JComboBox<>(new String[]{"Uscita", "Entrata"});
    private final JTextField amount = new JTextField();
    private final JTextField date = new JTextField(LocalDate.now().toString());
    private final JTextArea description = new JTextArea(2, 20);

    AddTransazioneArea(MoneyBoardWindow window, TransazioneAPI api, SezioneRisparmio section) {
        super("Nuovo movimento", section.getNome());
        field("Titolo", title);
        field("Tipo", kind);
        field("Importo (€)", amount);
        field("Data (AAAA-MM-GG)", date);
        field("Descrizione (facoltativa)", description);
        actions("Annulla", () -> window.openSection(section), "Salva movimento", () -> save(window, api, section));
    }

    private void save(MoneyBoardWindow window, TransazioneAPI api, SezioneRisparmio section) {
        String name = title.getText().strip();
        Double value = positiveAmount(amount.getText());
        String dateText = date.getText().strip();
        if (name.isEmpty()) {
            invalid(title, "Inserisci il titolo del movimento.");
        }
        if (value == null) {
            invalid(amount, "Inserisci un importo maggiore di zero, per esempio 25,50.");
        }
        try {
            dateText = LocalDate.parse(dateText).toString();
        } catch (DateTimeParseException error) {
            invalid(date, "Inserisci una data valida nel formato AAAA-MM-GG.");
        }
        if (!isInvalid()) {
            boolean income = kind.getSelectedIndex() == 1;
            var request = new CreateTransactionRequest(
                    name, description.getText().strip(), dateText, value, income, section.getNome());
            window.request(feedback, "Salvataggio in corso…", () -> {
                api.create(request);
                return null;
            }, result -> window.reloadSection(section), error -> {
                if (MoneyBoardWindow.rejected(error, 400, 409, 422)) {
                    invalid(amount, income ? "Controlla l’importo del movimento."
                            : "Controlla l’importo e il saldo disponibile.");
                } else {
                    MoneyBoardWindow.status(feedback, "Salvataggio non confermato. Verifica i movimenti.", true);
                }
            });
        }
    }
}
