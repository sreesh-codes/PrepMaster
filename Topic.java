package com.adaptivetutor.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class Topic {
    private String topicId;
    private String name;
    private String description;
    private List<String> difficultyLevels;

    public Topic(String name, String description, List<String> difficultyLevels) {
        this(UUID.randomUUID().toString(), name, description, difficultyLevels);
    }

    public Topic(String topicId, String name, String description, List<String> difficultyLevels) {
        this.topicId = topicId;
        this.name = name;
        this.description = description;
        setDifficultyLevels(difficultyLevels);
    }

    public String getTopicId() {
        return topicId;
    }

    public void setTopicId(String topicId) {
        this.topicId = topicId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getDifficultyLevels() {
        return Collections.unmodifiableList(new ArrayList<>(difficultyLevels));
    }

    public void setDifficultyLevels(List<String> difficultyLevels) {
        if (difficultyLevels == null || difficultyLevels.isEmpty()) {
            this.difficultyLevels = new ArrayList<>();
            return;
        }

        List<String> sanitized = new ArrayList<>();
        for (String level : difficultyLevels) {
            if (level == null || level.isBlank()) {
                continue;
            }
            sanitized.add(level.trim());
        }
        this.difficultyLevels = sanitized;
    }

    public boolean hasDifficultyLevel(String difficultyLevel) {
        if (difficultyLevel == null || difficultyLevel.isBlank()) {
            return false;
        }

        for (String level : difficultyLevels) {
            if (level.equalsIgnoreCase(difficultyLevel.trim())) {
                return true;
            }
        }
        return false;
    }
}
