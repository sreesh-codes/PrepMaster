package com.adaptivetutor.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class User {
    private String userId;
    private String username;
    private String email;
    private Map<String, List<Double>> performanceData;
    private List<SessionSummary> sessionHistory;
    private boolean admin;

    public User(String username, String email) {
        this.userId = UUID.randomUUID().toString();
        this.username = username;
        this.email = email;
        this.performanceData = new HashMap<>();
        this.sessionHistory = new ArrayList<>();
        this.admin = false;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isAdmin() {
        return admin;
    }

    public void setAdmin(boolean admin) {
        this.admin = admin;
    }

    public Map<String, List<Double>> getPerformanceData() {
        Map<String, List<Double>> copy = new HashMap<>();
        for (Map.Entry<String, List<Double>> entry : performanceData.entrySet()) {
            List<Double> scores = entry.getValue();
            if (scores == null || scores.isEmpty()) {
                continue;
            }
            copy.put(entry.getKey(), Collections.unmodifiableList(new ArrayList<>(scores)));
        }
        return Collections.unmodifiableMap(copy);
    }

    public void setPerformanceData(Map<String, List<Double>> performanceData) {
        if (performanceData == null) {
            this.performanceData = new HashMap<>();
            return;
        }

        Map<String, List<Double>> copy = new HashMap<>();
        for (Map.Entry<String, List<Double>> entry : performanceData.entrySet()) {
            String topic = entry.getKey();
            List<Double> scores = entry.getValue();
            if (topic == null || topic.isBlank() || scores == null) {
                continue;
            }

            List<Double> sanitizedScores = new ArrayList<>();
            for (Double rawScore : scores) {
                if (rawScore == null) {
                    continue;
                }
                double value = rawScore;
                if (Double.isNaN(value) || Double.isInfinite(value)) {
                    continue;
                }
                sanitizedScores.add(value);
            }

            if (!sanitizedScores.isEmpty()) {
                copy.put(topic.trim(), sanitizedScores);
            }
        }
        this.performanceData = copy;
    }

    public void addPerformanceScore(String topic, double score) {
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("Topic must not be null or blank");
        }
        if (Double.isNaN(score) || Double.isInfinite(score)) {
            throw new IllegalArgumentException("Score must be a finite number.");
        }

        String normalizedTopic = topic.trim();
        performanceData.computeIfAbsent(normalizedTopic, key -> new ArrayList<>()).add(score);
    }

    public double getAveragePerformance(String topic) {
        if (topic == null || topic.isBlank()) {
            return 0.0;
        }

        List<Double> scores = performanceData.get(topic.trim());
        if (scores == null || scores.isEmpty()) {
            return 0.0;
        }

        double sum = 0.0;
        for (double score : scores) {
            sum += score;
        }
        return sum / scores.size();
    }

    public List<SessionSummary> getSessionHistory() {
        List<SessionSummary> snapshot = new ArrayList<>();
        for (SessionSummary summary : sessionHistory) {
            if (summary != null) {
                snapshot.add(summary);
            }
        }
        return Collections.unmodifiableList(snapshot);
    }

    public void addSessionSummary(SessionSummary summary) {
        if (summary == null) {
            return;
        }
        sessionHistory.add(summary);
    }

    public void setSessionHistory(List<SessionSummary> history) {
        sessionHistory = new ArrayList<>();
        if (history == null) {
            return;
        }
        for (SessionSummary summary : history) {
            if (summary != null) {
                sessionHistory.add(summary);
            }
        }
    }
}
