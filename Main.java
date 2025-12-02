package com.adaptivetutor.main;

import com.adaptivetutor.model.Question;
import com.adaptivetutor.model.Session;
import com.adaptivetutor.model.User;
import com.adaptivetutor.repository.QuestionRepository;
import com.adaptivetutor.service.AnalyticsService;
import com.adaptivetutor.service.QuizEngine;
import com.adaptivetutor.service.UserManager;
import com.adaptivetutor.util.UserCsvStore;
import com.adaptivetutor.strategy.AdaptiveStrategy;
import com.adaptivetutor.strategy.BasicAdaptiveStrategy;
import com.adaptivetutor.util.DataSeeder;

import java.io.IOException;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Collectors;

public class Main {

    private static final String USERS_FILE = "data/users.dat";
    private static final String QUESTIONS_FILE = "data/questions.dat";

    private final Scanner scanner = new Scanner(System.in);
    private final UserManager userManager = new UserManager();
    private final QuestionRepository questionRepository = new QuestionRepository();
    private final AdaptiveStrategy adaptiveStrategy = new BasicAdaptiveStrategy();
    private final QuizEngine quizEngine = new QuizEngine(questionRepository, userManager, adaptiveStrategy);
    private final DataSeeder dataSeeder = new DataSeeder(userManager, questionRepository);
    private final AnalyticsService analyticsService = new AnalyticsService();

    public static void main(String[] args) {
        new Main().run();
    }

    private void run() {
        loadState();
        dataSeeder.seedIfEmpty();

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Select an option: ");
            running = handleMenuChoice(choice);
        }

        saveState();
        scanner.close();
        System.out.println("Goodbye!");
    }

    private void printMenu() {
        System.out.println("\n=== AdaptiveTutor ===");
        System.out.println("1) Register User");
        System.out.println("2) Start Quiz");
        System.out.println("3) View Performance");
        System.out.println("4) View Topic Statistics");
        System.out.println("5) View Improvement Over Time");
        System.out.println("6) View Recent Sessions");
        System.out.println("7) Reset Sample Data");
        System.out.println("8) Exit");
    }

    private boolean handleMenuChoice(int choice) {
        try {
            return switch (choice) {
                case 1 -> {
                    registerUserFlow();
                    yield true;
                }
                case 2 -> {
                    startQuizFlow();
                    yield true;
                }
                case 3 -> {
                    viewPerformanceFlow();
                    yield true;
                }
                case 4 -> {
                    viewTopicStatsFlow();
                    yield true;
                }
                case 5 -> {
                    viewImprovementFlow();
                    yield true;
                }
                case 6 -> {
                    viewSessionHistoryFlow();
                    yield true;
                }
                case 7 -> {
                    resetSampleDataFlow();
                    yield true;
                }
                case 8 -> false;
                default -> {
                    System.out.println("Please select a valid option (1-8).");
                    yield true;
                }
            };
        } catch (Exception e) {
            System.out.println("Operation failed: " + e.getMessage());
            return true;
        }
    }

    private void registerUserFlow() {
        String username = promptNonEmpty("Enter username: ");
        String email = promptEmail("Enter email: ");
        User user = userManager.registerUser(username, email);
        UserCsvStore.saveUsers(userManager.getAllUsers());
        dataSeeder.persistUsers();
        System.out.println("User registered or updated: " + user.getUsername());
    }

    private void startQuizFlow() {
        if (questionRepository.isEmpty()) {
            System.out.println("No questions available. Please add questions before starting a quiz.");
            return;
        }

        List<String> topics = questionRepository.getAvailableTopics();
        if (topics.isEmpty()) {
            System.out.println("No topics found in the repository.");
            return;
        }

        String topicDisplay = topics.stream()
                .map(this::capitalize)
                .collect(Collectors.joining(", "));
        System.out.println("Available topics: " + topicDisplay);
        String username = promptNonEmpty("Enter your username: ");
        String topicInput = promptNonEmpty("Enter topic to practice: ").toLowerCase();
        if (!topics.contains(topicInput)) {
            System.out.println("Topic not found. Please choose from the available topics.");
            return;
        }

        try {
            Session session = quizEngine.startQuizSession(username, topicInput);
            Question currentQuestion = session.getNextQuestion();
            while (currentQuestion != null) {
                System.out.println("\nQuestion:");
                currentQuestion.displayQuestion();
                String answer = promptAnswer("Your answer: ");
                currentQuestion = quizEngine.processAnswer(session, answer);
            }
            double scorePercent = session.getPerformanceScore() * 100;
            System.out.printf("Quiz completed! Score: %.2f%%%n", scorePercent);
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println("Unable to start quiz: " + e.getMessage());
        }
    }

    private void viewPerformanceFlow() {
        String username = promptNonEmpty("Enter username: ");
        String topic = promptNonEmpty("Enter topic: ").toLowerCase();
        User user = userManager.findUser(username);
        if (user == null) {
            System.out.println("User not found. Please register first.");
            return;
        }

        try {
            String report = quizEngine.generatePerformanceReport(user, topic);
            System.out.println(report);
        } catch (IllegalArgumentException e) {
            System.out.println("Unable to generate report: " + e.getMessage());
        }
    }

    private void viewTopicStatsFlow() {
        String username = promptNonEmpty("Enter username: ");
        User user = userManager.findUser(username);
        if (user == null) {
            System.out.println("User not found. Please register first.");
            return;
        }
        try {
            String report = analyticsService.buildTopicPerformanceReport(user);
            System.out.println(report);
        } catch (IllegalArgumentException e) {
            System.out.println("Unable to produce statistics: " + e.getMessage());
        }
    }

    private void viewImprovementFlow() {
        String username = promptNonEmpty("Enter username: ");
        User user = userManager.findUser(username);
        if (user == null) {
            System.out.println("User not found. Please register first.");
            return;
        }
        String topic = promptNonEmpty("Enter topic to analyze: ").toLowerCase();
        try {
            String report = analyticsService.buildImprovementReport(user, topic);
            System.out.println(report);
        } catch (IllegalArgumentException e) {
            System.out.println("Unable to compute improvement: " + e.getMessage());
        }
    }

    private void viewSessionHistoryFlow() {
        String username = promptNonEmpty("Enter username: ");
        User user = userManager.findUser(username);
        if (user == null) {
            System.out.println("User not found. Please register first.");
            return;
        }
        int limit = Math.max(1, readInt("How many recent sessions to show? "));
        String report = analyticsService.buildSessionHistoryReport(user, limit);
        System.out.println(report);
    }

    private void loadState() {
        try {
            userManager.loadUsersFromFile(USERS_FILE);
        } catch (IOException e) {
            System.out.println("Warning: Could not load users (" + e.getMessage() + "). Starting fresh.");
        }

        try {
            questionRepository.loadQuestionsFromFile(QUESTIONS_FILE);
        } catch (IOException e) {
            System.out.println("Warning: Could not load questions (" + e.getMessage() + "). Starting fresh.");
        }
    }

    private void saveState() {
        try {
            userManager.saveUsersToFile(USERS_FILE);
        } catch (IOException e) {
            System.out.println("Warning: Could not save users (" + e.getMessage() + ").");
        }

        try {
            questionRepository.saveQuestionsToFile(QUESTIONS_FILE);
        } catch (IOException e) {
            System.out.println("Warning: Could not save questions (" + e.getMessage() + ").");
        }
    }

    private void resetSampleDataFlow() {
        try {
            dataSeeder.resetAndSeed();
            saveState();
            System.out.println("Sample data has been reset.");
        } catch (Exception e) {
            System.out.println("Failed to reset data: " + e.getMessage());
        }
    }

    private int readInt(String message) {
        while (true) {
            System.out.print(message);
            String input = scanner.nextLine();
            try {
                return Integer.parseInt(input.trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a numeric value.");
            }
        }
    }

    private String prompt(String message) {
        System.out.print(message);
        return scanner.nextLine().trim();
    }

    private String promptRaw(String message) {
        System.out.print(message);
        return scanner.nextLine();
    }

    private String promptNonEmpty(String message) {
        while (true) {
            String input = prompt(message);
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("Input cannot be blank. Please try again.");
        }
    }

    private String promptEmail(String message) {
        while (true) {
            String input = promptNonEmpty(message);
            if (input.contains("@") && input.indexOf('@') == input.lastIndexOf('@') && input.indexOf('@') > 0 && input.indexOf('@') < input.length() - 1) {
                return input;
            }
            System.out.println("Please enter a valid email address.");
        }
    }

    private String promptAnswer(String message) {
        while (true) {
            String input = promptRaw(message);
            if (input != null && !input.trim().isEmpty()) {
                return input;
            }
            System.out.println("Answer cannot be blank.");
        }
    }

    private String capitalize(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        return value.substring(0, 1).toUpperCase() + value.substring(1);
    }
}
