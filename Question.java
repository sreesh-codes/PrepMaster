package com.adaptivetutor.model;

import java.util.Objects;

public abstract class Question {
    protected String id;
    protected String topic;
    protected String difficulty;
    protected String questionText;

    protected Question(String id, String topic, String difficulty, String questionText) {
        this.id = sanitize("id", id, true);
        this.topic = sanitize("topic", topic, true);
        this.difficulty = sanitize("difficulty", difficulty, true);
        this.questionText = sanitize("questionText", questionText, false);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = sanitize("id", id, true);
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = sanitize("topic", topic, true);
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = sanitize("difficulty", difficulty, true);
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = sanitize("questionText", questionText, false);
    }

    public abstract void displayQuestion();

    public abstract boolean checkAnswer(String userAnswer);

    @Override
    public String toString() {
        return "Question{" +
                "id='" + id + '\'' +
                ", topic='" + topic + '\'' +
                ", difficulty='" + difficulty + '\'' +
                ", questionText='" + questionText + '\'' +
                '}';
    }

    private String sanitize(String fieldName, String value, boolean trimValue) {
        Objects.requireNonNull(value, fieldName + " must not be null");
        String evaluated = value.trim();
        if (evaluated.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return trimValue ? evaluated : value;
    }
}
