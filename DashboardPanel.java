package com.adaptivetutor.gui;

import com.adaptivetutor.model.Session;
import com.adaptivetutor.model.User;
import com.adaptivetutor.service.QuizEngine;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.function.Consumer;

/**
 * Displays available topics and analytics shortcuts.
 */
public class DashboardPanel extends GradientPanel {

    public enum AnalyticsAction {
        TOPIC_STATS,
        IMPROVEMENT,
        RECENT_SESSIONS
    }

    private final User user;
    private final QuizEngine quizEngine;
    private final QuizSessionHandler quizSessionHandler;
    private final DefaultListModel<String> topicsModel = new DefaultListModel<>();
    private final JList<String> topicList = new JList<>(topicsModel);
    private Consumer<AnalyticsAction> analyticsHandler;
    private final JLabel topicDetails = new JLabel("Select a topic to view details.");

    public DashboardPanel(User user,
                          QuizEngine quizEngine,
                          List<String> topics,
                          QuizSessionHandler quizSessionHandler) {
        super(new Color(0x141E30), new Color(0x243B55));
        this.user = user;
        this.quizEngine = quizEngine;
        this.quizSessionHandler = quizSessionHandler;
        init();
        displayTopics(topics);
    }

    private void init() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 16, 16, 16));

        JPanel infoPanel = new JPanel(new GridLayout(2, 1));
        infoPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        JLabel header = new JLabel("Welcome back, " + user.getUsername(), SwingConstants.LEFT);
        header.setFont(header.getFont().deriveFont(18f));
        infoPanel.add(header);
        topicDetails.setForeground(new Color(80, 80, 80));
        infoPanel.add(topicDetails);
        add(infoPanel, BorderLayout.NORTH);

        add(new JScrollPane(topicList), BorderLayout.CENTER);
        topicList.addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (!e.getValueIsAdjusting()) {
                    int idx = topicList.getSelectedIndex();
                    if (idx >= 0) {
                        topicDetails.setText("Selected topic: " + topicsModel.get(idx) +
                                ". Use Start Quiz to practice or analytics buttons for insights.");
                    }
                }
            }
        });

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton startQuiz = new JButton("Start Quiz");
        startQuiz.addActionListener(e -> startQuiz(topicList.getSelectedIndex()));
        controls.add(startQuiz);

        JButton topicStats = new JButton("Topic Stats");
        topicStats.addActionListener(e -> triggerAnalytics(AnalyticsAction.TOPIC_STATS));
        controls.add(topicStats);

        JButton improvement = new JButton("Improvement");
        improvement.addActionListener(e -> triggerAnalytics(AnalyticsAction.IMPROVEMENT));
        controls.add(improvement);

        JButton recentSessions = new JButton("Recent Sessions");
        recentSessions.addActionListener(e -> triggerAnalytics(AnalyticsAction.RECENT_SESSIONS));
        controls.add(recentSessions);

        add(controls, BorderLayout.SOUTH);
    }

    private void triggerAnalytics(AnalyticsAction action) {
        if (analyticsHandler != null) {
            analyticsHandler.accept(action);
        }
    }

    /**
     * Refreshes the topic list.
     */
    public void displayTopics(List<String> topics) {
        topicsModel.clear();
        if (topics == null) {
            return;
        }
        for (String topic : topics) {
            topicsModel.addElement(topic);
        }
    }

    /**
     * Starts a quiz session using QuizEngine.
     */
    public void startQuiz(int quizId) {
        if (quizId < 0 || quizId >= topicsModel.size()) {
            JOptionPane.showMessageDialog(this, "Please select a topic first.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        String topic = topicsModel.get(quizId);
        try {
            Session session = quizEngine.startQuizSession(user.getUsername(), topic);
            if (quizSessionHandler != null) {
                quizSessionHandler.onSessionReady(session);
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Unable to start quiz", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void setAnalyticsHandler(Consumer<AnalyticsAction> analyticsHandler) {
        this.analyticsHandler = analyticsHandler;
    }

    @FunctionalInterface
    public interface QuizSessionHandler {
        void onSessionReady(Session session);
    }
}
