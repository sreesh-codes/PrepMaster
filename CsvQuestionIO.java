package com.adaptivetutor.util;

import com.adaptivetutor.model.MultipleChoiceQuestion;
import com.adaptivetutor.model.Question;
import com.adaptivetutor.model.ShortAnswerQuestion;
import com.adaptivetutor.repository.QuestionRepository;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Basic CSV importer/exporter for questions (pure Java).
 * Format:
 * id,topic,difficulty,type,questionText,options (| separated),correctIndex,expectedAnswer
 */
public final class CsvQuestionIO {

    private CsvQuestionIO() {
    }

    public static void exportQuestions(Path path, List<Question> questions) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(path)) {
            writer.write("id,topic,difficulty,type,questionText,options,correctIndex,expectedAnswer");
            writer.newLine();
            for (Question question : questions) {
                if (question instanceof MultipleChoiceQuestion mcq) {
                    writer.write(String.join(",",
                            escape(question.getId()),
                            escape(question.getTopic()),
                            escape(question.getDifficulty()),
                            "MCQ",
                            escape(question.getQuestionText()),
                            escape(String.join("|", mcq.getOptions())),
                            Integer.toString(mcq.getCorrectOptionIndex()),
                            ""));
                } else if (question instanceof ShortAnswerQuestion saq) {
                    writer.write(String.join(",",
                            escape(question.getId()),
                            escape(question.getTopic()),
                            escape(question.getDifficulty()),
                            "SAQ",
                            escape(question.getQuestionText()),
                            "",
                            "",
                            escape(saq.getExpectedAnswer())));
                } else {
                    continue;
                }
                writer.newLine();
            }
        }
    }

    public static List<Question> importQuestions(Path path) throws IOException {
        List<Question> imported = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = splitCsv(line);
                if (parts.length < 8) {
                    continue;
                }
                String id = unescape(parts[0]);
                if (id.isBlank()) {
                    id = UUID.randomUUID().toString();
                }
                String topic = unescape(parts[1]);
                String difficulty = unescape(parts[2]);
                String type = unescape(parts[3]);
                String questionText = unescape(parts[4]);
                if ("MCQ".equalsIgnoreCase(type)) {
                    String optionsRaw = unescape(parts[5]);
                    List<String> opts = new ArrayList<>();
                    if (!optionsRaw.isBlank()) {
                        for (String opt : optionsRaw.split("\\|")) {
                            opts.add(opt.trim());
                        }
                    }
                    int correctIndex = 0;
                    try {
                        correctIndex = Integer.parseInt(parts[6].trim());
                    } catch (NumberFormatException ignored) {
                    }
                    imported.add(new MultipleChoiceQuestion(id, topic, difficulty, questionText, opts, correctIndex));
                } else {
                    String expected = unescape(parts[7]);
                    imported.add(new ShortAnswerQuestion(id, topic, difficulty, questionText, expected));
                }
            }
        }
        return imported;
    }

    public static void importIntoRepository(Path path, QuestionRepository repository) throws IOException {
        List<Question> imported = importQuestions(path);
        for (Question question : imported) {
            repository.addQuestion(question);
        }
    }

    private static String escape(String input) {
        if (input == null) {
            return "";
        }
        return "\"" + input.replace("\"", "\"\"") + "\"";
    }

    private static String unescape(String input) {
        if (input == null) {
            return "";
        }
        String trimmed = input.trim();
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            trimmed = trimmed.substring(1, trimmed.length() - 1).replace("\"\"", "\"");
        }
        return trimmed;
    }

    private static String[] splitCsv(String line) {
        List<String> tokens = new ArrayList<>();
        boolean inQuotes = false;
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '\"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                tokens.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        tokens.add(current.toString());
        return tokens.toArray(new String[0]);
    }
}

