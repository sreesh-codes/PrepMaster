package com.adaptivetutor.strategy;

public interface AdaptiveStrategy {
    String getNextDifficultyLevel(String topic, double performance, String currentDifficulty);
}
