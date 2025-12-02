package com.adaptivetutor.gui;

import com.adaptivetutor.model.MultipleChoiceQuestion;
import com.adaptivetutor.model.Question;
import com.adaptivetutor.model.Session;
import com.adaptivetutor.model.ShortAnswerQuestion;
import com.adaptivetutor.service.QuizEngine;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.util.Objects;

/**
 * Runs a quiz session with gradient background, progress bars, and timers.
 */
public class QuizPanel extends GradientPanel {

    private final Session session;
    private final QuizEngine quizEngine;
    private final Runnable persistUsers;
    private final Runnable onQuizCompleted;

    private final QuestionPanel questionPanel = new QuestionPanel();
    private final JLabel progressLabel = new JLabel();
    private final JLabel topicLabel = new JLabel();
    private final JLabel questionTimerLabel = new JLabel();
    private final JLabel quizTimerLabel = new JLabel();
    private final JLabel feedbackLabel = new JLabel(" ");
    private final JProgressBar progressBar;

    private Question currentQuestion;
    private Timer perQuestionTimer;
    private Timer quizTimer;
    private int questionTimeLeft;
    private int quizTimeLeft;
    private static final int QUESTION_DURATION = 30;
    private static final int QUIZ_DURATION = 300;

    public QuizPanel(Session session,
                     QuizEngine quizEngine,
                     Runnable persistUsers,
                     Runnable onQuizCompleted) {
        super(new Color(0x141E30), new Color(0x243B55));
        this.session = Objects.requireNonNull(session);
        this.quizEngine = Objects.requireNonNull(quizEngine);
        this.persistUsers = persistUsers;
        this.onQuizCompleted = Objects.requireNonNull(onQuizCompleted);
        this.progressBar = new JProgressBar(0, Math.max(1, session.getTotalQuestions()));
        init();
    }

    private void init() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        topicLabel.setText("Topic: " + session.getTopic().getName());
        topicLabel.setForeground(Color.WHITE);
        topicLabel.setAlignmentX(CENTER_ALIGNMENT);

        JPanel timersPanel = new JPanel();
        timersPanel.setOpaque(false);
        timersPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        timersPanel.setLayout(new BoxLayout(timersPanel, BoxLayout.X_AXIS));
        questionTimerLabel.setForeground(new Color(255, 231, 150));
        quizTimerLabel.setForeground(new Color(200, 255, 200));
        timersPanel.add(questionTimerLabel);
        timersPanel.add(Box.createHorizontalGlue());
        timersPanel.add(quizTimerLabel);

        progressBar.setStringPainted(true);
        progressBar.setAlignmentX(CENTER_ALIGNMENT);

        JPanel statusPanel = new JPanel();
        statusPanel.setOpaque(false);
        statusPanel.setLayout(new BoxLayout(statusPanel, BoxLayout.Y_AXIS));
        statusPanel.add(topicLabel);
        statusPanel.add(Box.createVerticalStrut(6));
        progressLabel.setForeground(Color.WHITE);
        progressLabel.setAlignmentX(CENTER_ALIGNMENT);
        statusPanel.add(progressLabel);
        statusPanel.add(Box.createVerticalStrut(6));
        statusPanel.add(progressBar);
        statusPanel.add(Box.createVerticalStrut(6));
        statusPanel.add(timersPanel);
        feedbackLabel.setForeground(new Color(255, 255, 255));
        feedbackLabel.setAlignmentX(CENTER_ALIGNMENT);
        statusPanel.add(Box.createVerticalStrut(6));
        statusPanel.add(feedbackLabel);

        questionPanel.setAlignmentX(CENTER_ALIGNMENT);
        questionPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        questionPanel.setAnswerHandler(this::submitAnswer);

        add(statusPanel);
        add(Box.createVerticalStrut(20));
        add(questionPanel);
        add(Box.createVerticalGlue());

        quizTimeLeft = Math.max(QUIZ_DURATION, session.getTotalQuestions() * QUESTION_DURATION);
        startQuizTimer();
        loadNextQuestion(session.getNextQuestion());
    }

    private void startQuizTimer() {
        quizTimer = new Timer(1000, e -> {
            quizTimeLeft--;
            updateQuizTimerLabel();
            if (quizTimeLeft <= 0) {
                quizTimer.stop();
                JOptionPane.showMessageDialog(this, "Time's up! Auto-submitting quiz.", "Time expired", JOptionPane.INFORMATION_MESSAGE);
                finishQuiz();
            }
        });
        quizTimer.start();
    }

    private void startQuestionTimer() {
        if (perQuestionTimer != null) {
            perQuestionTimer.stop();
        }
        questionTimeLeft = QUESTION_DURATION;
        updateQuestionTimerLabel();
        perQuestionTimer = new Timer(1000, e -> {
            questionTimeLeft--;
            updateQuestionTimerLabel();
            if (questionTimeLeft <= 0) {
                perQuestionTimer.stop();
                submitAnswerInternal("");
            }
        });
        perQuestionTimer.start();
    }

    private void updateQuestionTimerLabel() {
        questionTimerLabel.setText(String.format("Question timer: %02d s", Math.max(0, questionTimeLeft)));
    }

    private void updateQuizTimerLabel() {
        int minutes = Math.max(0, quizTimeLeft) / 60;
        int seconds = Math.max(0, quizTimeLeft) % 60;
        quizTimerLabel.setText(String.format("Quiz timer: %02d:%02d", minutes, seconds));
    }

    /**
     * Returns the current question displayed to the user.
     */
    public Question getQuestion() {
        return currentQuestion;
    }

    /**
     * Submits the provided answer to the quiz engine and advances the session.
     */
    public void submitAnswer(String answer) {
        submitAnswerInternal(answer);
    }

    private void submitAnswerInternal(String answer) {
        if (perQuestionTimer != null) {
            perQuestionTimer.stop();
        }
        String effectiveAnswer = answer == null ? "" : answer;
        boolean correct = currentQuestion != null && currentQuestion.checkAnswer(effectiveAnswer);
        double scoreWeight = 0.0;
        if (correct) {
            scoreWeight = 1.0 + Math.max(0, questionTimeLeft) / (double) QUESTION_DURATION * 0.2;
        }
        Question next = quizEngine.processAnswer(session, effectiveAnswer, scoreWeight);
        showFeedback(correct);
        if (next == null) {
            finishQuiz();
            return;
        }
        loadNextQuestion(next);
    }

    private void finishQuiz() {
        if (perQuestionTimer != null) {
            perQuestionTimer.stop();
        }
        if (quizTimer != null) {
            quizTimer.stop();
        }
        if (persistUsers != null) {
            persistUsers.run();
        }
        if (!session.getIncorrectQuestions().isEmpty()) {
            StringBuilder analysis = new StringBuilder("Review your answers:\n");
            session.getIncorrectQuestions().forEach(question -> {
                analysis.append("- Topic: ").append(question.getTopic())
                        .append(" • Difficulty: ").append(question.getDifficulty())
                        .append("\n  Question: ").append(question.getQuestionText()).append("\n");
                if (question instanceof MultipleChoiceQuestion mcq) {
                    analysis.append("  Correct option: #")
                            .append(mcq.getCorrectOptionIndex() + 1)
                            .append(" (").append(mcq.getOptions().get(mcq.getCorrectOptionIndex())).append(")\n");
                } else if (question instanceof ShortAnswerQuestion saq) {
                    analysis.append("  Correct answer: ").append(saq.getExpectedAnswer()).append("\n");
                }
            });
            JOptionPane.showMessageDialog(this, analysis.toString(), "Review & Improvement", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Perfect score! Keep it up!", "Well done", JOptionPane.INFORMATION_MESSAGE);
        }
        onQuizCompleted.run();
    }

    private void loadNextQuestion(Question question) {
        currentQuestion = question;
        if (currentQuestion == null) {
            finishQuiz();
            return;
        }
        questionPanel.setQuestion(currentQuestion);
        int currentIndex = Math.min(session.getCurrentQuestionIndex() + 1, session.getTotalQuestions());
        progressLabel.setText(String.format("%d / %d", currentIndex, session.getTotalQuestions()));
        progressBar.setValue(session.getCurrentQuestionIndex());
        progressBar.setString(progressLabel.getText());
        startQuestionTimer();
    }

    private void showFeedback(boolean correct) {
        if (correct) {
            feedbackLabel.setText("Great job! That's correct.");
            feedbackLabel.setForeground(new Color(144, 238, 144));
        } else {
            feedbackLabel.setText("Let's try the next one.");
            feedbackLabel.setForeground(new Color(255, 204, 128));
        }
    }
}
