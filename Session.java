package com.adaptivetutor.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Session {
    private String sessionId;
    private User user;
    private Topic topic;
    private List<Question> questions;
    private Date startTime;
    private Date endTime;
    private int currentQuestionIndex;
    private int correctAnswers;
    private int totalQuestions;
    private final List<Question> incorrectQuestions = new ArrayList<>();
    private final List<String> servedQuestionIds = new ArrayList<>();

    public Session(User user, Topic topic) {
        this.sessionId = UUID.randomUUID().toString();
        this.user = Objects.requireNonNull(user, "User must not be null");
        this.topic = Objects.requireNonNull(topic, "Topic must not be null");
        this.questions = new ArrayList<>();
        this.currentQuestionIndex = 0;
        this.correctAnswers = 0;
        this.totalQuestions = 0;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = Objects.requireNonNull(user, "User must not be null");
    }

    public Topic getTopic() {
        return topic;
    }

    public void setTopic(Topic topic) {
        this.topic = Objects.requireNonNull(topic, "Topic must not be null");
    }

    public List<Question> getQuestions() {
        return Collections.unmodifiableList(new ArrayList<>(questions));
    }

    public void setQuestions(List<Question> questions) {
        List<Question> sanitizedQuestions = sanitizeQuestions(questions);
        this.questions = sanitizedQuestions;
        this.totalQuestions = sanitizedQuestions.size();
        this.currentQuestionIndex = 0;
        this.servedQuestionIds.clear();
        this.incorrectQuestions.clear();
    }

    public Date getStartTime() {
        return startTime == null ? null : new Date(startTime.getTime());
    }

    public void setStartTime(Date startTime) {
        this.startTime = startTime == null ? null : new Date(startTime.getTime());
    }

    public Date getEndTime() {
        return endTime == null ? null : new Date(endTime.getTime());
    }

    public void setEndTime(Date endTime) {
        this.endTime = endTime == null ? null : new Date(endTime.getTime());
    }

    public int getCurrentQuestionIndex() {
        return currentQuestionIndex;
    }

    public void setCurrentQuestionIndex(int currentQuestionIndex) {
        if (currentQuestionIndex < 0) {
            throw new IllegalArgumentException("Current question index cannot be negative");
        }
        this.currentQuestionIndex = currentQuestionIndex;
    }

    public int getCorrectAnswers() {
        return correctAnswers;
    }

    public void setCorrectAnswers(int correctAnswers) {
        if (correctAnswers < 0) {
            throw new IllegalArgumentException("Correct answers cannot be negative");
        }
        this.correctAnswers = correctAnswers;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(int totalQuestions) {
        if (totalQuestions < 0) {
            throw new IllegalArgumentException("Total questions cannot be negative");
        }
        this.totalQuestions = totalQuestions;
    }

    public void startSession() {
        if (questions.isEmpty()) {
            throw new IllegalStateException("Cannot start a session without questions");
        }
        this.startTime = new Date();
        this.endTime = null;
        this.currentQuestionIndex = 0;
        this.correctAnswers = 0;
        this.totalQuestions = questions.size();
        this.servedQuestionIds.clear();
        this.incorrectQuestions.clear();
    }

    public Question getNextQuestion() {
        ensureSessionHasStarted();
        if (currentQuestionIndex >= questions.size()) {
            return null;
        }
        Question next = questions.get(currentQuestionIndex);
        markServed(next);
        return next;
    }

    public boolean submitAnswer(String answer) {
        ensureSessionHasStarted();
        if (currentQuestionIndex >= questions.size()) {
            throw new IllegalStateException("No remaining questions to answer");
        }

        Question currentQuestion = questions.get(currentQuestionIndex);
        boolean isCorrect = currentQuestion.checkAnswer(answer);
        if (isCorrect) {
            correctAnswers++;
        } else {
            incorrectQuestions.add(currentQuestion);
        }
        currentQuestionIndex++;
        return isCorrect;
    }

    public void endSession() {
        ensureSessionHasStarted();
        this.endTime = new Date();
    }

    public double getPerformanceScore() {
        if (totalQuestions == 0) {
            return 0.0;
        }
        return (double) correctAnswers / totalQuestions;
    }

    public boolean isComplete() {
        return totalQuestions > 0 && currentQuestionIndex >= totalQuestions;
    }

    public SessionSummary toSummary() {
        if (startTime == null) {
            throw new IllegalStateException("Session has not started.");
        }
        Date summaryEnd = endTime == null ? new Date() : endTime;
        return new SessionSummary(
                sessionId,
                topic == null ? "unknown" : topic.getName(),
                getPerformanceScore(),
                correctAnswers,
                totalQuestions,
                startTime,
                summaryEnd
        );
    }

    private void ensureSessionHasStarted() {
        if (startTime == null) {
            throw new IllegalStateException("Session has not been started yet");
        }
    }

    private List<Question> sanitizeQuestions(List<Question> questions) {
        if (questions == null) {
            return new ArrayList<>();
        }

        List<Question> sanitized = new ArrayList<>();
        for (Question question : questions) {
            if (question != null) {
                sanitized.add(question);
            }
        }
        return sanitized;
    }

    public List<String> getServedQuestionIds() {
        return Collections.unmodifiableList(new ArrayList<>(servedQuestionIds));
    }

    public List<Question> getIncorrectQuestions() {
        return Collections.unmodifiableList(new ArrayList<>(incorrectQuestions));
    }

    public void addFollowUpQuestion(Question question) {
        if (question == null) {
            return;
        }
        questions.add(question);
        totalQuestions = questions.size();
    }

    private void markServed(Question question) {
        if (question == null) {
            return;
        }
        if (!servedQuestionIds.contains(question.getId())) {
            servedQuestionIds.add(question.getId());
        }
    }
}
