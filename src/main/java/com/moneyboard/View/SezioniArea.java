package com.moneyboard.View;

import com.moneyboard.API.SezioneAPI;
import com.moneyboard.Model.SezioneRisparmio;
import com.moneyboard.Style.Style;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;

final class SezioniArea extends JPanel {
    private final MoneyBoardWindow window;
    private final SezioneAPI api;
    private final JLabel total = Style.label("—", Style.MEDIUM.deriveFont(48f), Color.WHITE);
    private final JLabel feedback = Style.label("", Style.REGULAR, Style.MUTED);
    private final JLabel empty = Style.label("Crea la tua prima sezione per iniziare.",
            Style.REGULAR, Style.MUTED);
    private final SectionsGrid grid = new SectionsGrid();

    SezioniArea(MoneyBoardWindow window, SezioneAPI api) {
        super(new BorderLayout());
        this.window = window;
        this.api = api;
        setOpaque(false);
        JPanel content = Style.column();
        add(content);

        JPanel hero = Style.surface(Style.HERO, 24);
        JPanel summary = Style.column();
        JLabel title = Style.heading("Panoramica");
        title.setForeground(Color.WHITE);
        summary.add(title);
        summary.add(Box.createVerticalStrut(8));
        summary.add(Style.label("Saldo totale", Style.REGULAR, Style.MUTED));
        summary.add(total);
        hero.add(summary);
        content.add(hero);
        content.add(Box.createVerticalStrut(22));

        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(Style.label("Le tue sezioni", Style.MEDIUM.deriveFont(22f), Style.TEXT),
                BorderLayout.CENTER);
        JPanel actions = new JPanel(new GridLayout(1, 2, 8, 0));
        actions.setOpaque(false);
        actions.add(Style.secondary("Aggiorna", this::load));
        actions.add(Style.primary("+ Nuova sezione", window::newSection));
        heading.add(actions, BorderLayout.EAST);
        content.add(heading);
        content.add(Box.createVerticalStrut(12));
        feedback.setVisible(false);
        empty.setVisible(false);
        content.add(feedback);
        content.add(empty);
        content.add(grid);
    }

    void load() {
        window.request(feedback, "Caricamento sezioni…", api::getSezioni,
                sections -> render(sections == null ? List.of() : List.of(sections)),
                error -> MoneyBoardWindow.status(feedback, "Sezioni non disponibili. Premi Aggiorna.", true));
    }

    private void render(List<SezioneRisparmio> sections) {
        grid.removeAll();
        BigDecimal sum = BigDecimal.ZERO;
        boolean known = true;
        for (SezioneRisparmio section : sections) {
            grid.add(tile(section));
            Double balance = section.getSaldo();
            if (balance == null || !Double.isFinite(balance)) {
                known = false;
            } else {
                sum = sum.add(BigDecimal.valueOf(balance));
            }
        }
        total.setText(known ? Style.money(sum) : "—");
        empty.setVisible(sections.isEmpty());
        revalidate();
        repaint();
    }

    private JButton tile(SezioneRisparmio section) {
        JButton tile = Style.tile(() -> window.openSection(section));
        tile.setLayout(new BorderLayout());
        tile.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        tile.setPreferredSize(new Dimension(278, 151));
        String title = section.getNome();
        String balance = Style.money(section.getSaldo());
        tile.getAccessibleContext().setAccessibleName("Apri " + title + ", saldo " + balance);
        tile.setToolTipText(Style.tooltip(title));

        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        header.add(Style.label(title, Style.MEDIUM.deriveFont(16f), Style.TEXT), BorderLayout.CENTER);
        header.add(Style.label("→", Style.MEDIUM.deriveFont(18f), Style.PRIMARY), BorderLayout.EAST);
        tile.add(header, BorderLayout.NORTH);
        tile.add(Style.label(balance, Style.MEDIUM.deriveFont(26f), Style.TEXT), BorderLayout.CENTER);

        JPanel goal = Style.column();
        Double target = section.getObiettivo();
        goal.add(Style.label("Obiettivo " + Style.money(target), Style.REGULAR.deriveFont(13f), Style.MUTED));
        if (target != null && Double.isFinite(target) && target > 0
                && section.getSaldo() != null && Double.isFinite(section.getSaldo())) {
            double ratio = section.getSaldo() / target;
            JProgressBar progress = new JProgressBar(0, 100);
            progress.setValue((int) Math.round(Math.max(0, Math.min(1, ratio)) * 100));
            progress.setBackground(Style.HIGHLIGHT);
            progress.setForeground(Style.PRIMARY);
            progress.setBorderPainted(false);
            progress.setAlignmentX(Component.LEFT_ALIGNMENT);
            progress.setPreferredSize(new Dimension(1, 7));
            progress.getAccessibleContext().setAccessibleName("Avanzamento verso l’obiettivo");
            goal.add(Box.createVerticalStrut(7));
            goal.add(progress);
        }
        tile.add(goal, BorderLayout.SOUTH);
        return tile;
    }

    private static final class SectionsGrid extends JPanel {
        private static final int GAP = 14;
        private static final int MIN_TILE_WIDTH = 278;
        private final GridLayout layout = new GridLayout(0, 1, GAP, GAP);

        SectionsGrid() {
            setLayout(layout);
            setOpaque(false);
            setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        @Override
        public void setBounds(int x, int y, int width, int height) {
            super.setBounds(x, y, width, height);
            int columns = Math.max(1, Math.min(3, (width + GAP) / (MIN_TILE_WIDTH + GAP)));
            if (layout.getColumns() != columns) {
                layout.setColumns(columns);
                revalidate();
            }
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }
}
