package com.moneyboard;

import javax.swing.SwingUtilities;
import com.moneyboard.Style.Style;
import com.moneyboard.View.MoneyBoardWindow;

public class MainApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Style.install();
            new MoneyBoardWindow().setVisible(true);
        });
    }
}
