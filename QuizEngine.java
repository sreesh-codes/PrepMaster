package com.adaptivetutor.service;

import com.adaptivetutor.model.Question;
import com.adaptivetutor.model.Session;
import com.adaptivetutor.model.SessionSummary;
import com.adaptivetutor.model.Topic;
import com.adaptivetutor.model.User;
import com.adaptivetutor.repository.QuestionRepository;
import com.adaptivetutor.strategy.AdaptiveStrategy;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class QuizEngine {

    private final QuestionRepository questionRepository;
    private final UserManager userManager;
    private final AdaptiveStrategy adaptiveStrategy;

    public QuizEngine(QuestionRepository questionRepository,
                      UserManager userManager,
                      AdaptiveStrategy adaptiveStrategy) {
        this.questionRepository = Objects.requireNonNull(questionRepository, "Question repository must not be null");
        this.userManager = Objects.requireNonNull(userManager, "User manager must not be null");
        this.adaptiveStrategy = Objects.requireNonNull(adaptiveStrategy, "Adaptive strategy must not be null");
    }

    public Session startQuizSession(String username, String topic) {
        return startQuizSession(username, topic, null);
    }

    public Session startQuizSession(String username, String topic, String difficultyOverride) {
        String sanitizedUsername = sanitizeUsername(username);
        String sanitizedTopic = sanitizeTopic(topic);

        User user = userManager.findUser(sanitizedUsername);
        if (user == null) {
            throw new IllegalArgumentException("User not found: " + sanitizedUsername);
        }

        List<Question> allQuestions = questionRepository.getQuestionsByTopicAndDifficulty(sanitizedTopic, null);
        if (allQuestions.isEmpty()) {
            throw new IllegalStateException("No questions available for topic: " + sanitizedTopic);
        }

        List<Question> prioritizedQuestions;
        if (difficultyOverride != null && !difficultyOverride.isBlank()) {
            String normalized = normalizeDifficulty(difficultyOverride);
            prioritizedQuestions = filterQuestionsByDifficulty(allQuestions, normalized);
            if (prioritizedQuestions.isEmpty()) {
                throw new IllegalStateException("No questions available for the selected level.");
            }
        } else {
            double performance = user.getAveragePerformance(sanitizedTopic);
            String initialDifficulty = normalizeDifficulty(
                    adaptiveStrategy.getNextDifficultyLevel(sanitizedTopic, performance, null)
            );
            prioritizedQuestions = filterQuestionsByDifficulty(allQuestions, initialDifficulty);
            if (prioritizedQuestions.isEmpty()) {
                prioritizedQuestions = new ArrayList<>(allQuestions);
            }
        }

        Topic sessionTopic = new Topic(
                sanitizedTopic,
                "Adaptive quiz for " + sanitizedTopic,
                extractDifficultyLevels(allQuestions)
        );

        Session session = new Session(user, sessionTopic);
        session.setQuestions(prioritizedQuestions);
        session.startSession();
        return session;
    }

    public Question processAnswer(Session session, String answer) {
        return processAnswer(session, answer, 1.0);
    }

    public Question processAnswer(Session session, String answer, double scoreWeight) {
        Objects.requireNonNull(session, "Session must not be null");
        Question currentQuestion = session.getNextQuestion();
        if (currentQuestion == null) {
            endSessionQuietly(session);
            return null;
        }

        boolean correct = session.submitAnswer(answer);
        if (!correct) {
            Question similar = questionRepository.findSimilarQuestion(
                    session.getTopic().getName(),
                    currentQuestion.getDifficulty(),
                    session.getServedQuestionIds());
            if (similar != null) {
                session.addFollowUpQuestion(similar);
            }
        }
        session.getUser().addPerformanceScore(
                session.getTopic().getName(),
                correct ? scoreWeight : 0.0
        );

        if (session.getCurrentQuestionIndex() >= session.getTotalQuestions()) {
            endSessionQuietly(session);
            recordSessionSummary(session);
            return null;
        }

        return session.getNextQuestion();
    }

    public String generatePerformanceReport(User user, String topic) {
        Objects.requireNonNull(user, "User must not be null");
        String sanitizedTopic = sanitizeTopic(topic);

        double average = user.getAveragePerformance(sanitizedTopic);
        String level = adaptiveStrategy.getNextDifficultyLevel(sanitizedTopic, average, null);
        if (level == null || level.isBlank()) {
            level = "unspecified";
        }
        return String.format(
                "User %s scored %.2f%% accuracy on topic '%s'. Recommended next difficulty: %s.",
                user.getUsername(),
                average * 100,
                sanitizedTopic,
                level
        );
    }

    private String sanitizeUsername(String username) {
        Objects.requireNonNull(username, "Username must not be null");
        String trimmed = username.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Username must not be blank");
        }
        return trimmed;
    }

    private String sanitizeTopic(String topic) {
        Objects.requireNonNull(topic, "Topic must not be null");
        String trimmed = topic.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Topic must not be blank");
        }
        return trimmed;
    }

    private String normalizeDifficulty(String difficulty) {
        if (difficulty == null || difficulty.isBlank()) {
            return null;
        }
        return difficulty.trim().toLowerCase();
    }

    private List<Question> filterQuestionsByDifficulty(List<Question> questions, String difficulty) {
        if (difficulty == null) {
            return new ArrayList<>(questions);
        }

        List<Question> filtered = new ArrayList<>();
        for (Question question : questions) {
            String questionDifficulty = question.getDifficulty();
            if (questionDifficulty != null && questionDifficulty.trim().equalsIgnoreCase(difficulty)) {
                filtered.add(question);
            }
        }
        return filtered;
    }

    private List<String> extractDifficultyLevels(List<Question> questions) {
        Set<String> levels = new LinkedHashSet<>();
        for (Question question : questions) {
            String difficulty = question.getDifficulty();
            if (difficulty != null && !difficulty.isBlank()) {
                levels.add(difficulty.trim().toLowerCase());
            }
        }
        if (levels.isEmpty()) {
            levels.add("easy");
        }
        return new ArrayList<>(levels);
    }

    private void endSessionQuietly(Session session) {
        try {
            session.endSession();
        } catch (IllegalStateException ignored) {
        }
    }

    private void recordSessionSummary(Session session) {
        try {
            SessionSummary summary = session.toSummary();
            session.getUser().addSessionSummary(summary);
        } catch (IllegalStateException ignored) {
        }
    }
}

