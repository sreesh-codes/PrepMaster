package com.adaptivetutor.gui;

import com.adaptivetutor.model.Session;
import com.adaptivetutor.model.User;
import com.adaptivetutor.repository.QuestionRepository;
import com.adaptivetutor.service.AnalyticsService;
import com.adaptivetutor.service.QuizEngine;
import com.adaptivetutor.service.UserManager;
import com.adaptivetutor.strategy.AdaptiveStrategy;
import com.adaptivetutor.strategy.BasicAdaptiveStrategy;
import com.adaptivetutor.util.DataSeeder;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Entry point for the Swing-based user interface.
 */
public class AdaptiveTutorGUI extends JFrame {

    private final UserManager userManager;
    private final QuestionRepository questionRepository;
    private final AdaptiveStrategy adaptiveStrategy;
    private final QuizEngine quizEngine;
    private final AnalyticsService analyticsService;
    private final DataSeeder dataSeeder;
    private final Runnable persistUsersHook;

    private User currentUser;
    private List<String> availableTopics = new ArrayList<>();
    private String pendingSubject;
    private JButton adminButton;

    public AdaptiveTutorGUI() {
        super("Adaptive Tutor");
        this.userManager = new UserManager();
        this.questionRepository = new QuestionRepository();
        this.adaptiveStrategy = new BasicAdaptiveStrategy();
        this.quizEngine = new QuizEngine(questionRepository, userManager, adaptiveStrategy);
        this.analyticsService = new AnalyticsService();
        this.dataSeeder = new DataSeeder(userManager, questionRepository);
        this.persistUsersHook = () -> dataSeeder.persistUsers();
        initLookAndFeel();
        initUI();
    }

    private void initLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ClassNotFoundException | UnsupportedLookAndFeelException |
                 InstantiationException | IllegalAccessException ignored) {
        }
    }

    /**
     * Wires Swing components and loads initial state.
     */
    public final void initUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 680);
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        dataSeeder.seedIfEmpty();
        refreshTopics();

        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        JLabel title = new JLabel("Adaptive Tutor", SwingConstants.LEFT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        header.add(title, BorderLayout.WEST);
        JLabel subtitle = new JLabel("Personalized practice powered by adaptive strategies");
        subtitle.setForeground(new Color(90, 90, 90));
        header.add(subtitle, BorderLayout.CENTER);
        adminButton = new JButton("Admin");
        adminButton.addActionListener(e -> showAdminPanel());
        adminButton.setVisible(false);
        header.add(adminButton, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        swapPanel(new LoginPanel(userManager, this::handleLoginSuccess, persistUsersHook));
    }

    private void refreshTopics() {
        availableTopics = questionRepository.getAvailableTopics();
    }

    private void handleLoginSuccess(User user) {
        this.currentUser = user;
        JOptionPane.showMessageDialog(this, "Welcome, " + currentUser.getUsername() + "!");
        adminButton.setVisible(currentUser.isAdmin());
        showSubjectSelection();
    }

    /**
     * Legacy method retained for CLI parity.
     */
    public void loginUser(String username) {
        if (username == null || username.isBlank()) {
            JOptionPane.showMessageDialog(this, "Username cannot be blank.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        User user = userManager.findUser(username.trim());
        if (user == null) {
            JOptionPane.showMessageDialog(this, "User not found. Please try again.", "Login Failed", JOptionPane.WARNING_MESSAGE);
            return;
        }
        this.currentUser = user;
        JOptionPane.showMessageDialog(this, "Welcome, " + currentUser.getUsername() + "!");
        adminButton.setVisible(currentUser.isAdmin());
        showSubjectSelection();
    }

    @SuppressWarnings("unused")
    /**
     * Shows the dashboard panel with available topics and analytics buttons.
     */
    public void displayDashboard() {
        if (currentUser == null) {
            JOptionPane.showMessageDialog(this, "Please log in first.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        refreshTopics();
        showSubjectSelection();
    }

    private void showSubjectSelection() {
        refreshTopics();
        List<String> displayTopics = new ArrayList<>();
        for (String topic : availableTopics) {
            displayTopics.add(capitalize(topic));
        }
        Consumer<DashboardPanel.AnalyticsAction> analyticsInvoker =
                currentUser == null ? null : action -> showAnalytics(action, currentUser);
        SubjectSelectionPanel panel = new SubjectSelectionPanel(displayTopics, this::handleSubjectSelection, analyticsInvoker);
        swapPanel(panel);
    }

    private void handleSubjectSelection(String subject) {
        if (subject == null || subject.isBlank()) {
            return;
        }
        String normalized = subject.trim().toLowerCase();
        if (!availableTopics.contains(normalized)) {
            JOptionPane.showMessageDialog(this, "Subject \"" + subject + "\" doesn't exist yet. Try another.",
                    "Subject unavailable", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        this.pendingSubject = normalized;
        showLevelSelection();
    }

    private void showLevelSelection() {
        if (pendingSubject == null) {
            showSubjectSelection();
            return;
        }
        LevelSelectionPanel panel = new LevelSelectionPanel(capitalize(pendingSubject), this::handleLevelChosen);
        swapPanel(panel);
    }

    private void handleLevelChosen(String difficultyKey) {
        if (pendingSubject == null) {
            showSubjectSelection();
            return;
        }
        startQuizWithDifficulty(pendingSubject, difficultyKey);
    }

    private void showAdminPanel() {
        if (currentUser == null || !currentUser.isAdmin()) {
            JOptionPane.showMessageDialog(this, "Admin access only.");
            return;
        }
        AdminPanel panel = new AdminPanel(questionRepository, userManager, persistUsersHook, this::showSubjectSelection);
        swapPanel(panel);
    }

    @SuppressWarnings("unused")
    private void showAnalytics(DashboardPanel.AnalyticsAction action, User user) {
        String message;
        switch (action) {
            case TOPIC_STATS -> message = analyticsService.buildTopicPerformanceReport(user);
            case IMPROVEMENT -> {
                String topic = promptForTopic();
                if (topic == null) {
                    return;
                }
                message = analyticsService.buildImprovementReport(user, topic);
            }
            case RECENT_SESSIONS -> {
                String count = JOptionPane.showInputDialog(this, "How many sessions?", "5");
                if (count == null) {
                    return;
                }
                try {
                    int limit = Math.max(1, Integer.parseInt(count.trim()));
                    message = analyticsService.buildSessionHistoryReport(user, limit);
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(this, "Invalid number.", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }
            default -> message = "No analytics available.";
        }
        JOptionPane.showMessageDialog(this, message);
    }

    private String promptForTopic() {
        if (availableTopics.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No topics available.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        Object selection = JOptionPane.showInputDialog(this, "Choose topic", "Topics",
                JOptionPane.QUESTION_MESSAGE, null, availableTopics.toArray(), availableTopics.get(0));
        return selection == null ? null : selection.toString();
    }

    /**
     * Starts a quiz for the topic referenced by the provided index (legacy dashboard path).
     */
    public void startQuiz(int quizId) {
        if (currentUser == null) {
            JOptionPane.showMessageDialog(this, "Please log in first.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (availableTopics.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No quizzes available.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (quizId < 0 || quizId >= availableTopics.size()) {
            JOptionPane.showMessageDialog(this, "Invalid quiz selection.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String topic = availableTopics.get(quizId);
        try {
            Session session = quizEngine.startQuizSession(currentUser.getUsername(), topic);
            showQuizPanel(session);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Unable to start quiz", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void startQuizWithDifficulty(String topic, String difficulty) {
        if (currentUser == null) {
            JOptionPane.showMessageDialog(this, "Please log in first.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            Session session = quizEngine.startQuizSession(currentUser.getUsername(), topic, difficulty);
            showQuizPanel(session);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Unable to start quiz", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showQuizPanel(Session session) {
        QuizPanel quizPanel = new QuizPanel(session, quizEngine, persistUsersHook, () -> {
            JOptionPane.showMessageDialog(this,
                    String.format("Score: %.2f%%", session.getPerformanceScore() * 100));
            pendingSubject = null;
            showSubjectSelection();
        });
        swapPanel(quizPanel);
    }

    private void swapPanel(JPanel panel) {
        getContentPane().removeAll();
        add(panel, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            AdaptiveTutorGUI gui = new AdaptiveTutorGUI();
            gui.setVisible(true);
        });
    }

    private String capitalize(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        return value.substring(0, 1).toUpperCase() + value.substring(1);
    }
}
