package com.adaptivetutor.gui;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Gradient-backed panel that asks the learner which subject they want to study.
 */
public class SubjectSelectionPanel extends GradientPanel {

    private final JComboBox<String> subjectBox;
    private final Consumer<String> subjectHandler;

    public SubjectSelectionPanel(List<String> topics,
                                 Consumer<String> subjectHandler,
                                 Consumer<DashboardPanel.AnalyticsAction> analyticsHandler) {
        super(new Color(0x232526), new Color(0x414345));
        this.subjectHandler = Objects.requireNonNull(subjectHandler);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

        add(Box.createVerticalStrut(80));
        JLabel title = new JLabel("What would you like to study today?");
        title.setForeground(Color.WHITE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        title.setAlignmentX(CENTER_ALIGNMENT);
        add(title);

        add(Box.createVerticalStrut(20));
        JLabel subtitle = new JLabel("Choose a subject to continue");
        subtitle.setForeground(new Color(210, 210, 210));
        subtitle.setAlignmentX(CENTER_ALIGNMENT);
        add(subtitle);

        add(Box.createVerticalStrut(40));
        subjectBox = new JComboBox<>(topics.toArray(new String[0]));
        subjectBox.setEditable(true);
        subjectBox.setMaximumSize(new Dimension(320, 36));
        subjectBox.setAlignmentX(CENTER_ALIGNMENT);
        add(subjectBox);

        add(Box.createVerticalStrut(20));
        JButton continueBtn = new JButton("Continue");
        continueBtn.setAlignmentX(CENTER_ALIGNMENT);
        continueBtn.addActionListener(e -> submitSubject());
        add(continueBtn);
        if (analyticsHandler != null) {
            add(Box.createVerticalStrut(30));
            JLabel analyticsLabel = new JLabel("Need insights? Explore analytics:");
            analyticsLabel.setForeground(new Color(220, 220, 220));
            analyticsLabel.setAlignmentX(CENTER_ALIGNMENT);
            add(analyticsLabel);
            add(Box.createVerticalStrut(10));
            JPanel buttons = new JPanel();
            buttons.setOpaque(false);
            JButton performanceBtn = new JButton("View Performance");
            performanceBtn.addActionListener(e -> analyticsHandler.accept(DashboardPanel.AnalyticsAction.TOPIC_STATS));
            JButton improvementBtn = new JButton("Improvement");
            improvementBtn.addActionListener(e -> analyticsHandler.accept(DashboardPanel.AnalyticsAction.IMPROVEMENT));
            JButton sessionsBtn = new JButton("Recent Sessions");
            sessionsBtn.addActionListener(e -> analyticsHandler.accept(DashboardPanel.AnalyticsAction.RECENT_SESSIONS));
            buttons.add(performanceBtn);
            buttons.add(improvementBtn);
            buttons.add(sessionsBtn);
            add(buttons);
        }
        add(Box.createVerticalGlue());
    }

    private void submitSubject() {
        Object selection = subjectBox.getEditor().getItem();
        if (selection == null) {
            return;
        }
        String subject = selection.toString().trim();
        if (subject.isEmpty()) {
            return;
        }
        subjectHandler.accept(subject);
    }
}

