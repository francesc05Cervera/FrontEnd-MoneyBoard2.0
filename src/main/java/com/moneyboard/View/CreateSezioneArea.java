package com.moneyboard.View;

import com.moneyboard.API.SezioneAPI;
import com.moneyboard.Model.SectionCreateRequest;
import javax.swing.JTextField;

final class CreateSezioneArea extends EditorPanel {
    private final JTextField name = new JTextField();
    private final JTextField amount = new JTextField();

    CreateSezioneArea(MoneyBoardWindow window, SezioneAPI api) {
        super("Nuova sezione", "");
        field("Nome", name);
        field("Obiettivo (€)", amount);
        actions("Annulla", window::home, "Crea sezione", () -> create(window, api));
    }

    private void create(MoneyBoardWindow window, SezioneAPI api) {
        String title = name.getText().strip();
        Double goal = positiveAmount(amount.getText());
        if (title.isEmpty()) {
            invalid(name, "Inserisci il nome della sezione.");
        }
        if (goal == null) {
            invalid(amount, "Inserisci un valore maggiore di zero, per esempio 25,50.");
        }
        if (!isInvalid()) {
            window.request(feedback, "Creazione in corso…", () -> {
                api.create(new SectionCreateRequest(title, goal));
                return null;
            }, result -> window.home(), error -> {
                if (MoneyBoardWindow.rejected(error, 400, 409, 422)) {
                    invalid(name, "Controlla che il nome della sezione sia disponibile.");
                } else {
                    MoneyBoardWindow.status(feedback, "Creazione non confermata. Aggiorna le sezioni.", true);
                }
            });
        }
    }
}
