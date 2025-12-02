package com.adaptivetutor.model;

public class ShortAnswerQuestion extends Question {
    private String expectedAnswer;

    public ShortAnswerQuestion(String id,
                               String topic,
                               String difficulty,
                               String questionText,
                               String expectedAnswer) {
        super(id, topic, difficulty, questionText);
        this.expectedAnswer = expectedAnswer;
    }

    public String getExpectedAnswer() {
        return expectedAnswer;
    }

    public void setExpectedAnswer(String expectedAnswer) {
        this.expectedAnswer = expectedAnswer;
    }

    @Override
    public void displayQuestion() {
        System.out.println(getQuestionText());
    }

    @Override
    public boolean checkAnswer(String userAnswer) {
        if (userAnswer == null || expectedAnswer == null) {
            return false;
        }

        String normalizedUserAnswer = userAnswer.trim();
        String normalizedExpected = expectedAnswer.trim();

        if (normalizedUserAnswer.isEmpty() || normalizedExpected.isEmpty()) {
            return false;
        }

        return normalizedExpected.equalsIgnoreCase(normalizedUserAnswer);
    }
}
