package com.adaptivetutor.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MultipleChoiceQuestion extends Question {
    private List<String> options = new ArrayList<>();
    private int correctOptionIndex = -1;

    public MultipleChoiceQuestion(String id,
                                  String topic,
                                  String difficulty,
                                  String questionText,
                                  List<String> options,
                                  int correctOptionIndex) {
        super(id, topic, difficulty, questionText);
        setOptions(options);
        setCorrectOptionIndex(correctOptionIndex);
    }

    public List<String> getOptions() {
        return Collections.unmodifiableList(new ArrayList<>(options));
    }

    public void setOptions(List<String> options) {
        List<String> sanitizedOptions = sanitizeOptions(options);
        this.options = sanitizedOptions;

        if (correctOptionIndex >= sanitizedOptions.size()) {
            correctOptionIndex = -1;
        }
    }

    public int getCorrectOptionIndex() {
        return correctOptionIndex;
    }

    public void setCorrectOptionIndex(int correctOptionIndex) {
        if (options.isEmpty()) {
            throw new IllegalStateException("Options must be set before defining the correct option.");
        }
        if (correctOptionIndex < 0 || correctOptionIndex >= options.size()) {
            throw new IllegalArgumentException("Correct option index must reference an existing option.");
        }
        this.correctOptionIndex = correctOptionIndex;
    }

    private List<String> sanitizeOptions(List<String> options) {
        if (options == null) {
            throw new IllegalArgumentException("Options must not be null.");
        }

        List<String> sanitized = new ArrayList<>();
        for (String option : options) {
            if (option == null || option.isBlank()) {
                throw new IllegalArgumentException("Options must not contain null or blank values.");
            }
            sanitized.add(option);
        }

        if (sanitized.size() < 2) {
            throw new IllegalArgumentException("Multiple choice questions need at least two options.");
        }

        return sanitized;
    }

    @Override
    public void displayQuestion() {
        System.out.println(getQuestionText());
        for (int i = 0; i < options.size(); i++) {
            System.out.printf("%d) %s%n", i + 1, options.get(i));
        }
    }

    @Override
    public boolean checkAnswer(String userAnswer) {
        if (userAnswer == null || options.isEmpty() || correctOptionIndex < 0) {
            return false;
        }

        String trimmed = userAnswer.trim();
        if (trimmed.isEmpty()) {
            return false;
        }

        try {
            int answerIndex = Integer.parseInt(trimmed) - 1;
            return answerIndex == correctOptionIndex;
        } catch (NumberFormatException ignored) {
        }

        String correctOption = options.get(correctOptionIndex);
        return correctOption.equalsIgnoreCase(trimmed);
    }
}
