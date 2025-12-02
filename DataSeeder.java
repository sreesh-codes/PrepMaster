package com.adaptivetutor.util;

import com.adaptivetutor.model.MultipleChoiceQuestion;
import com.adaptivetutor.model.Question;
import com.adaptivetutor.model.ShortAnswerQuestion;
import com.adaptivetutor.model.User;
import com.adaptivetutor.repository.QuestionRepository;
import com.adaptivetutor.service.UserManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class DataSeeder {

    private final UserManager userManager;
    private final QuestionRepository questionRepository;
    private static final Path USER_DATA_FILE = Paths.get("data", "users.dat");

    public DataSeeder(UserManager userManager, QuestionRepository questionRepository) {
        this.userManager = Objects.requireNonNull(userManager, "UserManager must not be null");
        this.questionRepository = Objects.requireNonNull(questionRepository, "QuestionRepository must not be null");
        this.userManager.configurePersistence(USER_DATA_FILE, true);
    }

    public void seedIfEmpty() {
        boolean usersLoaded = loadUsersFromBinary();
        if (!usersLoaded) {
            userManager.clear();
            if (!populateUsersFromCsv()) {
                populateDefaultUsers();
            }
            persistUsers();
        }
        if (questionRepository.isEmpty()) {
            populateQuestions();
        }
    }

    public void resetAndSeed() {
        userManager.clear();
        questionRepository.clear();

        boolean loadedFromCsv = populateUsersFromCsv();
        if (!loadedFromCsv) {
            populateDefaultUsers();
        }
        populateQuestions();
        persistUsers();
    }

    public void persistUsers() {
        userManager.persistNow();
        UserCsvStore.saveUsers(userManager.getAllUsers());
    }

    private void populateDefaultUsers() {
        User admin = userManager.registerUser("admin", "admin@adaptivetutor.com");
        admin.setAdmin(true);

        User alice = userManager.registerUser("alice", "alice@example.com");
        recordPerformance(alice, "math", 1.0, 0.8, 0.9);
        recordPerformance(alice, "science", 0.7, 0.9);
        recordPerformance(alice, "history", 0.6);

        User bob = userManager.registerUser("bob", "bob@example.com");
        recordPerformance(bob, "programming", 1.0, 1.0, 0.9);
        recordPerformance(bob, "math", 0.5, 0.4);
        recordPerformance(bob, "language", 0.8);

        User charlie = userManager.registerUser("charlie", "charlie@example.com");
        recordPerformance(charlie, "science", 0.6, 0.7, 0.8);
        recordPerformance(charlie, "history", 0.9, 0.85);
        recordPerformance(charlie, "geography", 0.75);
    }

    private boolean populateUsersFromCsv() {
        List<UserCsvStore.CsvUser> entries = UserCsvStore.readUsers();
        if (entries.isEmpty()) {
            return false;
        }
        for (UserCsvStore.CsvUser entry : entries) {
            User user = userManager.registerUser(entry.username(), entry.email());
            user.setAdmin(entry.admin());
        }
        seedSamplePerformance();
        return true;
    }

    private boolean loadUsersFromBinary() {
        try {
            if (!Files.exists(USER_DATA_FILE)) {
                return false;
            }
            userManager.loadUsersFromFile(USER_DATA_FILE.toString());
            return !userManager.isEmpty();
        } catch (IOException ex) {
            System.err.println("Failed to load user data: " + ex.getMessage());
            return false;
        }
    }

    private void seedSamplePerformance() {
        User alice = userManager.findUser("alice");
        if (alice != null) {
            recordPerformance(alice, "math", 1.0, 0.8, 0.9);
            recordPerformance(alice, "science", 0.7, 0.9);
            recordPerformance(alice, "history", 0.6);
        }
        User bob = userManager.findUser("bob");
        if (bob != null) {
            recordPerformance(bob, "programming", 1.0, 1.0, 0.9);
            recordPerformance(bob, "math", 0.5, 0.4);
            recordPerformance(bob, "language", 0.8);
        }
        User charlie = userManager.findUser("charlie");
        if (charlie != null) {
            recordPerformance(charlie, "science", 0.6, 0.7, 0.8);
            recordPerformance(charlie, "history", 0.9, 0.85);
            recordPerformance(charlie, "geography", 0.75);
        }
        User admin = userManager.findUser("admin");
        if (admin != null) {
            admin.setAdmin(true);
        }
    }

    private void recordPerformance(User user, String topic, double... scores) {
        for (double score : scores) {
            user.addPerformanceScore(topic, score);
        }
    }

    private void populateQuestions() {
        List<Question> bank = new ArrayList<>();
        addMathQuestions(bank);
        addScienceQuestions(bank);
        addHistoryQuestions(bank);
        addProgrammingQuestions(bank);
        addLanguageQuestions(bank);
        addGeographyQuestions(bank);

        for (Question question : bank) {
            questionRepository.addQuestion(question);
        }
    }

    private void addMathQuestions(List<Question> bank) {
        bank.add(new MultipleChoiceQuestion(
                "math-mcq-01",
                "math",
                "easy",
                "What is 3 + 5?",
                List.of("6", "7", "8", "9"),
                2
        ));
        bank.add(new MultipleChoiceQuestion(
                "math-mcq-02",
                "math",
                "easy",
                "What is the square root of 144?",
                List.of("10", "11", "12", "13"),
                2
        ));
        bank.add(new MultipleChoiceQuestion(
                "math-mcq-03",
                "math",
                "moderate",
                "Solve for x: 2x = 14",
                List.of("5", "6", "7", "8"),
                2
        ));
        bank.add(new MultipleChoiceQuestion(
                "math-mcq-04",
                "math",
                "moderate",
                "What is the derivative of x^2?",
                List.of("x", "2x", "x^2", "2"),
                1
        ));
        bank.add(new ShortAnswerQuestion(
                "math-sa-05",
                "math",
                "hard",
                "What is the integral of 1/x dx?",
                "ln|x| + C"
        ));
        bank.add(new ShortAnswerQuestion(
                "math-sa-06",
                "math",
                "hard",
                "What is Euler's number rounded to two decimals?",
                "2.72"
        ));
        bank.add(new MultipleChoiceQuestion(
                "math-mcq-07",
                "math",
                "easy",
                "What is the area of a triangle with base 6 cm and height 4 cm?",
                List.of("10 cm^2", "12 cm^2", "18 cm^2", "24 cm^2"),
                1
        ));
        bank.add(new MultipleChoiceQuestion(
                "math-mcq-08",
                "math",
                "moderate",
                "What is log10(1000)?",
                List.of("1", "2", "3", "4"),
                2
        ));
        bank.add(new ShortAnswerQuestion(
                "math-sa-09",
                "math",
                "moderate",
                "State the Pythagorean theorem.",
                "a^2 + b^2 = c^2"
        ));
        bank.add(new ShortAnswerQuestion(
                "math-sa-10",
                "math",
                "hard",
                "What is the derivative of sin(x)?",
                "cos(x)"
        ));
    }

    private void addScienceQuestions(List<Question> bank) {
        bank.add(new MultipleChoiceQuestion(
                "sci-mcq-01",
                "science",
                "easy",
                "What planet is known as the Red Planet?",
                List.of("Earth", "Mars", "Venus", "Jupiter"),
                1
        ));
        bank.add(new MultipleChoiceQuestion(
                "sci-mcq-02",
                "science",
                "easy",
                "What gas do plants absorb from the atmosphere?",
                List.of("Oxygen", "Carbon Dioxide", "Nitrogen", "Helium"),
                1
        ));
        bank.add(new MultipleChoiceQuestion(
                "sci-mcq-03",
                "science",
                "moderate",
                "What is the chemical symbol for gold?",
                List.of("Ag", "Au", "Gd", "Go"),
                1
        ));
        bank.add(new MultipleChoiceQuestion(
                "sci-mcq-04",
                "science",
                "moderate",
                "Which part of the cell contains genetic material?",
                List.of("Nucleus", "Cytoplasm", "Membrane", "Ribosome"),
                0
        ));
        bank.add(new ShortAnswerQuestion(
                "sci-sa-05",
                "science",
                "hard",
                "Name the process by which plants make their food.",
                "Photosynthesis"
        ));
        bank.add(new ShortAnswerQuestion(
                "sci-sa-06",
                "science",
                "hard",
                "What is the powerhouse of the cell?",
                "Mitochondria"
        ));
        bank.add(new MultipleChoiceQuestion(
                "sci-mcq-07",
                "science",
                "easy",
                "Water boils at what temperature at sea level?",
                List.of("50°C", "75°C", "100°C", "150°C"),
                2
        ));
        bank.add(new MultipleChoiceQuestion(
                "sci-mcq-08",
                "science",
                "moderate",
                "What gas protects Earth from harmful UV radiation?",
                List.of("Carbon dioxide", "Ozone", "Hydrogen", "Helium"),
                1
        ));
        bank.add(new ShortAnswerQuestion(
                "sci-sa-09",
                "science",
                "moderate",
                "Name the force that keeps planets in orbit around the sun.",
                "Gravity"
        ));
        bank.add(new ShortAnswerQuestion(
                "sci-sa-10",
                "science",
                "hard",
                "What is the chemical formula for table salt?",
                "NaCl"
        ));
    }

    private void addHistoryQuestions(List<Question> bank) {
        bank.add(new MultipleChoiceQuestion(
                "hist-mcq-01",
                "history",
                "easy",
                "Who was the first President of the United States?",
                List.of("George Washington", "Abraham Lincoln", "John Adams", "Thomas Jefferson"),
                0
        ));
        bank.add(new MultipleChoiceQuestion(
                "hist-mcq-02",
                "history",
                "easy",
                "In which year did World War II end?",
                List.of("1942", "1945", "1948", "1950"),
                1
        ));
        bank.add(new MultipleChoiceQuestion(
                "hist-mcq-03",
                "history",
                "moderate",
                "Which civilization built Machu Picchu?",
                List.of("Aztec", "Maya", "Inca", "Olmec"),
                2
        ));
        bank.add(new MultipleChoiceQuestion(
                "hist-mcq-04",
                "history",
                "moderate",
                "The Magna Carta was signed in which country?",
                List.of("France", "England", "Spain", "Germany"),
                1
        ));
        bank.add(new ShortAnswerQuestion(
                "hist-sa-05",
                "history",
                "hard",
                "Who wrote the Communist Manifesto?",
                "Karl Marx"
        ));
        bank.add(new ShortAnswerQuestion(
                "hist-sa-06",
                "history",
                "hard",
                "Which war is also known as the Great War?",
                "World War I"
        ));
        bank.add(new MultipleChoiceQuestion(
                "hist-mcq-07",
                "history",
                "easy",
                "Who wrote the Declaration of Independence?",
                List.of("George Washington", "Thomas Jefferson", "Benjamin Franklin", "James Madison"),
                1
        ));
        bank.add(new MultipleChoiceQuestion(
                "hist-mcq-08",
                "history",
                "moderate",
                "Which empire was ruled by Genghis Khan?",
                List.of("Roman Empire", "Ottoman Empire", "Mongol Empire", "British Empire"),
                2
        ));
        bank.add(new ShortAnswerQuestion(
                "hist-sa-09",
                "history",
                "moderate",
                "Name the ship on which pilgrims sailed to America in 1620.",
                "Mayflower"
        ));
        bank.add(new ShortAnswerQuestion(
                "hist-sa-10",
                "history",
                "hard",
                "What was the primary purpose of the Marshall Plan?",
                "Rebuild Europe after WWII"
        ));
    }

    private void addProgrammingQuestions(List<Question> bank) {
        bank.add(new MultipleChoiceQuestion(
                "prog-mcq-01",
                "programming",
                "easy",
                "Which language is primarily used for Android development?",
                List.of("Swift", "Kotlin", "Ruby", "Go"),
                1
        ));
        bank.add(new MultipleChoiceQuestion(
                "prog-mcq-02",
                "programming",
                "easy",
                "What does HTML stand for?",
                List.of("HyperText Markup Language", "HighText Machine Language", "Hyperlinking Text Module Language", "Home Tool Markup Language"),
                0
        ));
        bank.add(new MultipleChoiceQuestion(
                "prog-mcq-03",
                "programming",
                "moderate",
                "Which data structure operates on a FIFO basis?",
                List.of("Stack", "Queue", "Tree", "Graph"),
                1
        ));
        bank.add(new MultipleChoiceQuestion(
                "prog-mcq-04",
                "programming",
                "moderate",
                "Which keyword is used to inherit a class in Java?",
                List.of("implements", "extends", "inherits", "instanceof"),
                1
        ));
        bank.add(new ShortAnswerQuestion(
                "prog-sa-05",
                "programming",
                "hard",
                "Name the algorithmic technique that breaks a problem into subproblems, solves them, and combines results.",
                "Divide and conquer"
        ));
        bank.add(new ShortAnswerQuestion(
                "prog-sa-06",
                "programming",
                "hard",
                "What keyword prevents a method from being overridden in Java?",
                "final"
        ));
        bank.add(new MultipleChoiceQuestion(
                "prog-mcq-07",
                "programming",
                "easy",
                "Which symbol denotes a single-line comment in Java?",
                List.of("//", "/* */", "#", "<!-- -->"),
                0
        ));
        bank.add(new MultipleChoiceQuestion(
                "prog-mcq-08",
                "programming",
                "moderate",
                "Which data structure provides O(1) average lookup time?",
                List.of("LinkedList", "ArrayList", "HashMap", "TreeMap"),
                2
        ));
        bank.add(new ShortAnswerQuestion(
                "prog-sa-09",
                "programming",
                "moderate",
                "Name the design pattern that ensures only one instance of a class exists.",
                "Singleton"
        ));
        bank.add(new ShortAnswerQuestion(
                "prog-sa-10",
                "programming",
                "hard",
                "What is tail recursion?",
                "Recursion where the last operation is the recursive call"
        ));
    }

    private void addLanguageQuestions(List<Question> bank) {
        bank.add(new MultipleChoiceQuestion(
                "lang-mcq-01",
                "language",
                "easy",
                "Select the synonym for 'happy'.",
                List.of("Sad", "Joyful", "Angry", "Tired"),
                1
        ));
        bank.add(new MultipleChoiceQuestion(
                "lang-mcq-02",
                "language",
                "easy",
                "Which word is a noun?",
                List.of("Run", "Blue", "Apple", "Quickly"),
                2
        ));
        bank.add(new MultipleChoiceQuestion(
                "lang-mcq-03",
                "language",
                "moderate",
                "Choose the correct spelling.",
                List.of("Accomodate", "Acommodate", "Accommodate", "Acommodete"),
                2
        ));
        bank.add(new MultipleChoiceQuestion(
                "lang-mcq-04",
                "language",
                "moderate",
                "Identify the figure of speech: 'The wind whispered through the trees.'",
                List.of("Simile", "Metaphor", "Personification", "Hyperbole"),
                2
        ));
        bank.add(new ShortAnswerQuestion(
                "lang-sa-05",
                "language",
                "hard",
                "What is the term for a word with the same pronunciation but different meaning?",
                "Homonym"
        ));
        bank.add(new ShortAnswerQuestion(
                "lang-sa-06",
                "language",
                "hard",
                "Provide the plural form of 'cactus'.",
                "cacti"
        ));
        bank.add(new MultipleChoiceQuestion(
                "lang-mcq-07",
                "language",
                "easy",
                "Which word is an adjective?",
                List.of("Swiftly", "Happiness", "Gentle", "Run"),
                2
        ));
        bank.add(new MultipleChoiceQuestion(
                "lang-mcq-08",
                "language",
                "moderate",
                "Select the correct homophone to complete the sentence: 'She read the ____ story.'",
                List.of("tail", "tale", "tall", "tile"),
                1
        ));
        bank.add(new ShortAnswerQuestion(
                "lang-sa-09",
                "language",
                "moderate",
                "Define an oxymoron.",
                "A figure of speech that pairs contradictory terms"
        ));
        bank.add(new ShortAnswerQuestion(
                "lang-sa-10",
                "language",
                "hard",
                "What is the superlative form of 'good'?",
                "Best"
        ));
    }

    private void addGeographyQuestions(List<Question> bank) {
        bank.add(new MultipleChoiceQuestion(
                "geo-mcq-01",
                "geography",
                "easy",
                "Which is the largest ocean on Earth?",
                List.of("Atlantic", "Indian", "Pacific", "Arctic"),
                2
        ));
        bank.add(new MultipleChoiceQuestion(
                "geo-mcq-02",
                "geography",
                "easy",
                "Mount Everest is located on the border of which two countries?",
                List.of("China and India", "Nepal and China", "India and Nepal", "Bhutan and China"),
                1
        ));
        bank.add(new MultipleChoiceQuestion(
                "geo-mcq-03",
                "geography",
                "moderate",
                "Which river flows through Paris?",
                List.of("Seine", "Danube", "Thames", "Rhine"),
                0
        ));
        bank.add(new MultipleChoiceQuestion(
                "geo-mcq-04",
                "geography",
                "moderate",
                "Which desert is the largest hot desert in the world?",
                List.of("Gobi", "Kalahari", "Sahara", "Arabian"),
                2
        ));
        bank.add(new ShortAnswerQuestion(
                "geo-sa-05",
                "geography",
                "hard",
                "What is the capital of Australia?",
                "Canberra"
        ));
        bank.add(new ShortAnswerQuestion(
                "geo-sa-06",
                "geography",
                "hard",
                "Name the imaginary line that divides the Earth into Northern and Southern Hemispheres.",
                "Equator"
        ));
        bank.add(new MultipleChoiceQuestion(
                "geo-mcq-07",
                "geography",
                "easy",
                "Which continent is the smallest by land area?",
                List.of("Australia", "Europe", "South America", "Africa"),
                0
        ));
        bank.add(new MultipleChoiceQuestion(
                "geo-mcq-08",
                "geography",
                "moderate",
                "Which country has the longest coastline?",
                List.of("Russia", "Canada", "Australia", "Indonesia"),
                1
        ));
        bank.add(new ShortAnswerQuestion(
                "geo-sa-09",
                "geography",
                "moderate",
                "What is the capital of New Zealand?",
                "Wellington"
        ));
        bank.add(new ShortAnswerQuestion(
                "geo-sa-10",
                "geography",
                "hard",
                "What mountain range forms a natural border between France and Spain?",
                "Pyrenees"
        ));
    }
}



