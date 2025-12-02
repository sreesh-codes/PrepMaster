package com.adaptivetutor.model;

import java.io.Serializable;
import java.util.Date;
import java.util.Objects;

/**
 * Lightweight snapshot of a completed session used for reporting/analytics.
 */
public class SessionSummary implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String sessionId;
    private final String topic;
    private final double score;
    private final int correctAnswers;
    private final int totalQuestions;
    private final Date startTime;
    private final Date endTime;

    public SessionSummary(String sessionId,
                          String topic,
                          double score,
                          int correctAnswers,
                          int totalQuestions,
                          Date startTime,
                          Date endTime) {
        this.sessionId = Objects.requireNonNull(sessionId, "sessionId must not be null");
        this.topic = Objects.requireNonNull(topic, "topic must not be null");
        this.score = score;
        this.correctAnswers = correctAnswers;
        this.totalQuestions = totalQuestions;
        this.startTime = startTime == null ? null : new Date(startTime.getTime());
        this.endTime = endTime == null ? null : new Date(endTime.getTime());
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getTopic() {
        return topic;
    }

    public double getScore() {
        return score;
    }

    public int getCorrectAnswers() {
        return correctAnswers;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public Date getStartTime() {
        return startTime == null ? null : new Date(startTime.getTime());
    }

    public Date getEndTime() {
        return endTime == null ? null : new Date(endTime.getTime());
    }
}



