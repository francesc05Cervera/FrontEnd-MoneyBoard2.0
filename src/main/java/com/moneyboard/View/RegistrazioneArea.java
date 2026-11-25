package com.moneyboard.View;

import com.moneyboard.API.UtenteAPI;
import com.moneyboard.Model.UserCreateRequest;
import java.util.Arrays;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

final class RegistrazioneArea extends EditorPanel {
    private final JTextField username = new JTextField();
    private final JTextField email = new JTextField();
    private final JPasswordField password = new JPasswordField();

    RegistrazioneArea(MoneyBoardWindow window, UtenteAPI api, String suggestedEmail) {
        super("Crea account", "");
        email.setText(suggestedEmail);
        field("Nome utente", username);
        field("Email", email);
        field("Password", password);
        actions("Torna all’accesso", () -> window.login(email.getText().strip(), ""), "Registrati",
                () -> register(window, api));
    }

    private void register(MoneyBoardWindow window, UtenteAPI api) {
        String name = username.getText().strip();
        String address = email.getText().strip();
        char[] secret = password.getPassword();
        String enteredPassword = new String(secret);
        Arrays.fill(secret, '\0');
        if (name.isEmpty()) {
            invalid(username, "Inserisci un nome utente.");
        }
        if (!validEmail(address)) {
            invalid(email, "Inserisci un indirizzo email valido.");
        }
        if (enteredPassword.isBlank()) {
            invalid(password, "Inserisci una password.");
        }
        if (!isInvalid()) {
            window.request(feedback, "Registrazione in corso…", () -> {
                api.register(new UserCreateRequest(name, address, enteredPassword));
                return null;
            }, result -> {
                password.setText("");
                window.login(address, "");
            }, error -> {
                if (MoneyBoardWindow.rejected(error, 400, 409, 422)) {
                    invalid(email, "Controlla l’email. Potrebbe essere già registrata.");
                } else {
                    MoneyBoardWindow.status(feedback, "Registrazione non disponibile. Riprova.", true);
                }
            });
        }
    }
}
