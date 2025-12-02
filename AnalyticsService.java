package com.adaptivetutor.service;

import com.adaptivetutor.model.SessionSummary;
import com.adaptivetutor.model.User;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Helper service that aggregates analytics and reporting data for a user.
 */
public class AnalyticsService {

    private static final DecimalFormat PERCENT = new DecimalFormat("0.00%");
    private static final SimpleDateFormat DATE_FORMAT =
            new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

    public String buildImprovementReport(User user, String topic) {
        Objects.requireNonNull(user, "User must not be null");
        Objects.requireNonNull(topic, "Topic must not be null");
        String normalizedTopic = topic.trim().toLowerCase();
        if (normalizedTopic.isEmpty()) {
            throw new IllegalArgumentException("Topic must not be blank");
        }

        List<SessionSummary> history = filterHistoryByTopic(user.getSessionHistory(), normalizedTopic);
        if (history.size() < 2) {
            return "Not enough history to evaluate improvement for '" + normalizedTopic + "'.";
        }

        SessionSummary first = history.get(0);
        SessionSummary latest = history.get(history.size() - 1);
        double delta = latest.getScore() - first.getScore();
        String trend = delta > 0
                ? "Improved by " + PERCENT.format(delta)
                : delta < 0
                    ? "Declined by " + PERCENT.format(Math.abs(delta))
                    : "No change detected";

        return String.format(
                "Topic '%s': %s (from %s on %s to %s on %s)",
                normalizedTopic,
                trend,
                PERCENT.format(first.getScore()),
                formatDate(first.getEndTime()),
                PERCENT.format(latest.getScore()),
                formatDate(latest.getEndTime())
        );
    }

    public String buildTopicPerformanceReport(User user) {
        Objects.requireNonNull(user, "User must not be null");
        Map<String, List<Double>> performanceData = user.getPerformanceData();
        if (performanceData.isEmpty()) {
            return "No performance data available.";
        }

        StringBuilder report = new StringBuilder("Topic Performance:\n");
        performanceData.forEach((topic, scores) -> {
            double avg = scores.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            double best = scores.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
            double worst = scores.stream().mapToDouble(Double::doubleValue).min().orElse(0.0);
            report.append(String.format(
                    "- %s: avg %s (best %s, worst %s across %d attempts)%n",
                    topic,
                    PERCENT.format(avg),
                    PERCENT.format(best),
                    PERCENT.format(worst),
                    scores.size()
            ));
        });
        return report.toString();
    }

    public String buildSessionHistoryReport(User user, int limit) {
        Objects.requireNonNull(user, "User must not be null");
        if (limit <= 0) {
            throw new IllegalArgumentException("Limit must be positive");
        }

        List<SessionSummary> history = new ArrayList<>(user.getSessionHistory());
        if (history.isEmpty()) {
            return "No session history recorded.";
        }

        history.sort(Comparator.comparing(SessionSummary::getEndTime, Comparator.nullsLast(Comparator.naturalOrder())));

        StringBuilder report = new StringBuilder("Recent Sessions:\n");
        int start = Math.max(0, history.size() - limit);
        for (int i = history.size() - 1; i >= start; i--) {
            SessionSummary summary = history.get(i);
            report.append(String.format(
                    "- %s on %s: %s (%d/%d correct)%n",
                    summary.getTopic(),
                    formatDate(summary.getEndTime()),
                    PERCENT.format(summary.getScore()),
                    summary.getCorrectAnswers(),
                    summary.getTotalQuestions()
            ));
        }
        return report.toString();
    }

    private List<SessionSummary> filterHistoryByTopic(List<SessionSummary> history, String topic) {
        List<SessionSummary> filtered = new ArrayList<>();
        for (SessionSummary summary : history) {
            if (summary != null && summary.getTopic() != null &&
                    summary.getTopic().trim().equalsIgnoreCase(topic)) {
                filtered.add(summary);
            }
        }
        filtered.sort(Comparator.comparing(SessionSummary::getEndTime, Comparator.nullsLast(Comparator.naturalOrder())));
        return filtered;
    }

    private String formatDate(java.util.Date date) {
        if (date == null) {
            return "unknown date";
        }
        return DATE_FORMAT.format(date);
    }
}



