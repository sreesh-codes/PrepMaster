package com.adaptivetutor.gui;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Lets the learner choose their comfort level before starting a quiz.
 */
public class LevelSelectionPanel extends GradientPanel {

    private final JComboBox<String> levelBox;
    private final Consumer<String> levelHandler;
    private final Map<String, String> levelToDifficulty = new LinkedHashMap<>();

    public LevelSelectionPanel(String subject, Consumer<String> levelHandler) {
        super(new Color(0x2193b0), new Color(0x6dd5ed));
        this.levelHandler = Objects.requireNonNull(levelHandler);
        levelToDifficulty.put("Beginner", "easy");
        levelToDifficulty.put("Intermediate", "moderate");
        levelToDifficulty.put("Advanced", "hard");

        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

        add(Box.createVerticalStrut(100));
        JLabel title = new JLabel("Select your level for " + subject);
        title.setForeground(Color.WHITE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 30f));
        title.setAlignmentX(CENTER_ALIGNMENT);
        add(title);

        add(Box.createVerticalStrut(20));
        JLabel instructions = new JLabel("We'll tailor questions to match your comfort zone.");
        instructions.setForeground(new Color(235, 235, 235));
        instructions.setAlignmentX(CENTER_ALIGNMENT);
        add(instructions);

        add(Box.createVerticalStrut(40));
        levelBox = new JComboBox<>(levelToDifficulty.keySet().toArray(new String[0]));
        levelBox.setMaximumSize(new Dimension(280, 36));
        levelBox.setAlignmentX(CENTER_ALIGNMENT);
        add(levelBox);

        add(Box.createVerticalStrut(20));
        JButton continueBtn = new JButton("Start practicing");
        continueBtn.setAlignmentX(CENTER_ALIGNMENT);
        continueBtn.addActionListener(e -> {
            String selection = (String) levelBox.getSelectedItem();
            if (selection != null) {
                this.levelHandler.accept(levelToDifficulty.get(selection));
            }
        });
        add(continueBtn);
        add(Box.createVerticalGlue());
    }
}

