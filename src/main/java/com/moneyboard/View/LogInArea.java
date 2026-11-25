package com.moneyboard.View;

import com.moneyboard.API.UtenteAPI;
import com.moneyboard.Model.LoginRequest;
import com.moneyboard.Model.UserSession;
import java.util.Arrays;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

final class LogInArea extends EditorPanel {
    private final JTextField email = new JTextField();
    private final JPasswordField password = new JPasswordField();

    LogInArea(MoneyBoardWindow window, UtenteAPI api, String suggestedEmail, String message) {
        super("Accedi", "Accedi per vedere le tue sezioni di risparmio.");
        email.setText(suggestedEmail);
        field("Email", email);
        field("Password", password);
        actions("Crea account", () -> window.register(email.getText().strip()), "Accedi",
                () -> login(window, api));
        MoneyBoardWindow.status(feedback, message, true);
    }

    private void login(MoneyBoardWindow window, UtenteAPI api) {
        String address = email.getText().strip();
        char[] secret = password.getPassword();
        String enteredPassword = new String(secret);
        Arrays.fill(secret, '\0');
        if (!validEmail(address)) {
            invalid(email, "Inserisci un indirizzo email valido.");
        }
        if (enteredPassword.isBlank()) {
            invalid(password, "Inserisci la password.");
        }
        if (!isInvalid()) {
            window.request(feedback, "Accesso in corso…", () -> api.login(new LoginRequest(address, enteredPassword)),
                    user -> {
                        UserSession.getInstance().setUtente(user);
                        password.setText("");
                        window.home();
                    }, error -> {
                        if (MoneyBoardWindow.rejected(error, 400, 401, 403)) {
                            invalid(password, "Email o password errata. Riprova.");
                        } else {
                            MoneyBoardWindow.status(feedback, "Accesso non disponibile. Riprova.", true);
                        }
                    });
        }
    }
}
