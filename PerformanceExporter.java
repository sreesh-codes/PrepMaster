package com.adaptivetutor.util;

import com.adaptivetutor.model.SessionSummary;
import com.adaptivetutor.model.User;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Exports user performance data to CSV or text files.
 */
public final class PerformanceExporter {

    private PerformanceExporter() {
    }

    public static void exportUserPerformance(User user, Path csvPath) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(csvPath)) {
            writer.write("topic,average,best,worst,attempts");
            writer.newLine();
            for (Map.Entry<String, List<Double>> entry : user.getPerformanceData().entrySet()) {
                List<Double> scores = entry.getValue();
                double avg = scores.stream().mapToDouble(Double::doubleValue).average().orElse(0);
                double best = scores.stream().mapToDouble(Double::doubleValue).max().orElse(0);
                double worst = scores.stream().mapToDouble(Double::doubleValue).min().orElse(0);
                writer.write(String.format("%s,%.2f,%.2f,%.2f,%d%n",
                        entry.getKey(),
                        avg,
                        best,
                        worst,
                        scores.size()));
            }
        }
    }

    public static void exportSessionSummaries(User user, Path csvPath) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(csvPath)) {
            writer.write("sessionId,topic,score,correct,total,startTime,endTime");
            writer.newLine();
            for (SessionSummary summary : user.getSessionHistory()) {
                writer.write(String.format("%s,%s,%.2f,%d,%d,%s,%s%n",
                        summary.getSessionId(),
                        summary.getTopic(),
                        summary.getScore(),
                        summary.getCorrectAnswers(),
                        summary.getTotalQuestions(),
                        summary.getStartTime(),
                        summary.getEndTime()));
            }
        }
    }
}

