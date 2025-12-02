package com.adaptivetutor.strategy;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class BasicAdaptiveStrategy implements AdaptiveStrategy {
    private final Map<String, TopicAdjustment> topicAdjustments = new HashMap<>();

    @Override
    public String getNextDifficultyLevel(String topic, double performance, String currentDifficulty) {
        String normalizedTopic = topic == null ? "" : topic.trim().toLowerCase();
        TopicAdjustment adjustment = topicAdjustments.get(normalizedTopic);

        String baseDifficulty;
        if (Double.isNaN(performance) || Double.isInfinite(performance)) {
            performance = 0.0;
        }

        if (performance > 0.8) {
            baseDifficulty = "hard";
        } else if (performance > 0.5) {
            baseDifficulty = "moderate";
        } else {
            baseDifficulty = "easy";
        }

        if (adjustment != null) {
            return adjustment.adjust(baseDifficulty, currentDifficulty);
        }

        return baseDifficulty;
    }

    public void registerTopicAdjustment(String topic, TopicAdjustment adjustment) {
        Objects.requireNonNull(adjustment, "Adjustment must not be null");
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("Topic must not be null or blank");
        }
        topicAdjustments.put(topic.trim().toLowerCase(), adjustment);
    }

    public interface TopicAdjustment {
        String adjust(String proposedDifficulty, String currentDifficulty);
    }
}
