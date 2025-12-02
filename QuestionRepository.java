package com.adaptivetutor.repository;

import com.adaptivetutor.model.MultipleChoiceQuestion;
import com.adaptivetutor.model.Question;
import com.adaptivetutor.model.ShortAnswerQuestion;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class QuestionRepository {

    private final Map<String, List<Question>> questions = new HashMap<>();

    public synchronized void addQuestion(Question question) {
        Objects.requireNonNull(question, "Question must not be null");
        String topicKey = normalize(question.getTopic());
        questions.computeIfAbsent(topicKey, key -> new ArrayList<>()).add(question);
    }

    public synchronized List<Question> getQuestionsByTopicAndDifficulty(String topic, String difficulty) {
        String topicKey = normalize(topic);
        List<Question> topicQuestions = questions.getOrDefault(topicKey, Collections.emptyList());

        if (difficulty == null || difficulty.isBlank()) {
            return new ArrayList<>(topicQuestions);
        }

        String difficultyKey = difficulty.trim().toLowerCase();
        List<Question> filtered = new ArrayList<>();
        for (Question question : topicQuestions) {
            if (question.getDifficulty() != null && question.getDifficulty().trim().equalsIgnoreCase(difficultyKey)) {
                filtered.add(question);
            }
        }
        return filtered;
    }

    public synchronized boolean isEmpty() {
        for (List<Question> topicQuestions : questions.values()) {
            if (!topicQuestions.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public synchronized List<String> getAvailableTopics() {
        List<String> topics = new ArrayList<>();
        for (Map.Entry<String, List<Question>> entry : questions.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                topics.add(entry.getKey());
            }
        }
        Collections.sort(topics);
        return topics;
    }

    public synchronized void clear() {
        questions.clear();
    }

    public synchronized List<Question> getAllQuestions() {
        List<Question> all = new ArrayList<>();
        for (List<Question> topicQuestions : questions.values()) {
            all.addAll(topicQuestions);
        }
        return all;
    }

    public synchronized void removeQuestion(String id) {
        for (List<Question> topicQuestions : questions.values()) {
            topicQuestions.removeIf(q -> q.getId().equals(id));
        }
    }

    public synchronized Question findById(String id) {
        for (List<Question> topicQuestions : questions.values()) {
            for (Question question : topicQuestions) {
                if (question.getId().equals(id)) {
                    return question;
                }
            }
        }
        return null;
    }

    public synchronized Question findSimilarQuestion(String topic, String difficulty, List<String> excludeIds) {
        String topicKey = normalize(topic);
        List<Question> topicQuestions = questions.getOrDefault(topicKey, Collections.emptyList());
        for (Question question : topicQuestions) {
            boolean difficultyMatches = difficulty == null
                    || question.getDifficulty() == null
                    || question.getDifficulty().trim().equalsIgnoreCase(difficulty.trim());
            boolean notExcluded = excludeIds == null || !excludeIds.contains(question.getId());
            if (difficultyMatches && notExcluded) {
                return question;
            }
        }
        return null;
    }

    public synchronized void addTopic(String topic) {
        String key = normalize(topic);
        questions.computeIfAbsent(key, k -> new ArrayList<>());
    }

    public synchronized boolean removeTopicIfEmpty(String topic) {
        String key = normalize(topic);
        List<Question> topicQuestions = questions.get(key);
        if (topicQuestions == null || topicQuestions.isEmpty()) {
            questions.remove(key);
            return true;
        }
        return false;
    }

    public synchronized void loadQuestionsFromFile(String filename) throws IOException {
        Path path = Paths.get(filename);
        if (!Files.exists(path)) {
            questions.clear();
            return;
        }

        try (ObjectInputStream inputStream =
                     new ObjectInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            Object data = inputStream.readObject();
            if (!(data instanceof List<?> rawList)) {
                throw new IOException("Unexpected data format in questions file.");
            }

            Map<String, List<Question>> loaded = new HashMap<>();
            for (Object item : rawList) {
                if (item instanceof QuestionRecord record) {
                    Question question = record.toQuestion();
                    if (question != null) {
                        String topicKey = normalize(question.getTopic());
                        loaded.computeIfAbsent(topicKey, key -> new ArrayList<>()).add(question);
                    }
                }
            }

            questions.clear();
            questions.putAll(loaded);
        } catch (ClassNotFoundException e) {
            throw new IOException("Failed to deserialize questions data.", e);
        }
    }

    public synchronized void saveQuestionsToFile(String filename) throws IOException {
        Path path = Paths.get(filename);
        Path parent = path.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }

        List<QuestionRecord> records = new ArrayList<>();
        for (List<Question> topicQuestions : questions.values()) {
            for (Question question : topicQuestions) {
                QuestionRecord record = QuestionRecord.fromQuestion(question);
                if (record != null) {
                    records.add(record);
                }
            }
        }

        try (ObjectOutputStream outputStream =
                     new ObjectOutputStream(new BufferedOutputStream(Files.newOutputStream(path)))) {
            outputStream.writeObject(records);
        }
    }

    private String normalize(String topic) {
        if (topic == null) {
            return "";
        }
        return topic.trim().toLowerCase();
    }

    private static final class QuestionRecord implements Serializable {
        private static final long serialVersionUID = 1L;

        private String type;
        private String id;
        private String topic;
        private String difficulty;
        private String questionText;
        private List<String> options;
        private int correctOptionIndex;
        private String expectedAnswer;

        static QuestionRecord fromQuestion(Question question) {
            QuestionRecord record = new QuestionRecord();
            record.id = question.getId();
            record.topic = question.getTopic();
            record.difficulty = question.getDifficulty();
            record.questionText = question.getQuestionText();

            if (question instanceof MultipleChoiceQuestion mcq) {
                record.type = MultipleChoiceQuestion.class.getSimpleName();
                record.options = new ArrayList<>(mcq.getOptions());
                record.correctOptionIndex = mcq.getCorrectOptionIndex();
            } else if (question instanceof ShortAnswerQuestion saq) {
                record.type = ShortAnswerQuestion.class.getSimpleName();
                record.expectedAnswer = saq.getExpectedAnswer();
            } else {
                return null;
            }
            return record;
        }

        Question toQuestion() {
            if (type == null) {
                return null;
            }
            if (type.equals(MultipleChoiceQuestion.class.getSimpleName()) && options != null) {
                try {
                    return new MultipleChoiceQuestion(id, topic, difficulty, questionText, options, correctOptionIndex);
                } catch (IllegalArgumentException | IllegalStateException e) {
                    return null;
                }
            }
            if (type.equals(ShortAnswerQuestion.class.getSimpleName()) && expectedAnswer != null) {
                return new ShortAnswerQuestion(id, topic, difficulty, questionText, expectedAnswer);
            }
            return null;
        }
    }
}

