package com.adaptivetutor.gui;

import com.adaptivetutor.model.MultipleChoiceQuestion;
import com.adaptivetutor.model.Question;
import com.adaptivetutor.model.ShortAnswerQuestion;
import com.adaptivetutor.model.User;
import com.adaptivetutor.repository.QuestionRepository;
import com.adaptivetutor.service.UserManager;
import com.adaptivetutor.util.CsvQuestionIO;
import com.adaptivetutor.util.PerformanceExporter;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.Color;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Basic admin console for managing questions, topics, and user performance.
 */
public class AdminPanel extends GradientPanel {

    private final QuestionRepository questionRepository;
    private final UserManager userManager;
    private final Runnable onClose;

    private final Runnable persistUsers;

    public AdminPanel(QuestionRepository questionRepository,
                      UserManager userManager,
                      Runnable persistUsers,
                      Runnable onClose) {
        super(new Color(0x000428), new Color(0x004e92));
        this.questionRepository = Objects.requireNonNull(questionRepository);
        this.userManager = Objects.requireNonNull(userManager);
        this.persistUsers = persistUsers;
        this.onClose = Objects.requireNonNull(onClose);
        init();
    }

    private void init() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JLabel title = new JLabel("Administrator Console");
        title.setForeground(Color.WHITE);
        title.setAlignmentX(CENTER_ALIGNMENT);
        title.setFont(title.getFont().deriveFont(28f));
        add(title);
        add(Box.createVerticalStrut(10));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Questions", buildQuestionTab());
        tabs.addTab("Topics", buildTopicTab());
        tabs.addTab("Users & Reports", buildUserTab());
        add(tabs);

        JButton closeBtn = new JButton("Back to learning");
        closeBtn.setAlignmentX(CENTER_ALIGNMENT);
        closeBtn.addActionListener(e -> onClose.run());
        add(Box.createVerticalStrut(10));
        add(closeBtn);
    }

    private JPanel buildQuestionTab() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));

        DefaultListModel<Question> model = new DefaultListModel<>();
        questionRepository.getAllQuestions().forEach(model::addElement);
        JList<Question> list = new JList<>(model);
        list.setCellRenderer((lst, value, index, selected, focus) -> {
            JLabel lbl = new JLabel(value.getTopic() + " • " + value.getDifficulty() + " • " + value.getQuestionText());
            if (selected) {
                lbl.setOpaque(true);
                lbl.setBackground(new Color(70, 90, 130));
                lbl.setForeground(Color.WHITE);
            }
            return lbl;
        });
        panel.add(new JScrollPane(list));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 0));

        JTextField topicField = new JTextField();
        JTextField difficultyField = new JTextField("easy");
        JTextField typeField = new JTextField("MCQ");
        JTextArea questionArea = new JTextArea(5, 20);
        JTextArea optionsArea = new JTextArea(4, 20);
        JTextField correctField = new JTextField("1");
        JTextField answerField = new JTextField();

        form.add(labeled("Topic", topicField));
        form.add(labeled("Difficulty (easy/moderate/hard)", difficultyField));
        form.add(labeled("Type (MCQ/SAQ)", typeField));
        form.add(labeled("Question text", new JScrollPane(questionArea)));
        form.add(labeled("Options (comma separated for MCQ)", new JScrollPane(optionsArea)));
        form.add(labeled("Correct option index (MCQ)", correctField));
        form.add(labeled("Expected answer (SAQ)", answerField));

        JButton addBtn = new JButton("Add question");
        addBtn.addActionListener(e -> {
            try {
                String topic = topicField.getText().trim();
                String difficulty = difficultyField.getText().trim();
                String type = typeField.getText().trim();
                String text = questionArea.getText().trim();
                if (topic.isEmpty() || difficulty.isEmpty() || type.isEmpty() || text.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "All fields except options must be filled.");
                    return;
                }
                Question newQuestion;
                if ("mcq".equalsIgnoreCase(type)) {
                    String[] options = optionsArea.getText().split(",");
                    List<String> optionList = new java.util.ArrayList<>();
                    for (String opt : options) {
                        if (!opt.trim().isEmpty()) {
                            optionList.add(opt.trim());
                        }
                    }
                    int correctIndex = Integer.parseInt(correctField.getText().trim());
                    newQuestion = new MultipleChoiceQuestion(
                            java.util.UUID.randomUUID().toString(),
                            topic,
                            difficulty,
                            text,
                            optionList,
                            correctIndex - 1);
                } else {
                    newQuestion = new ShortAnswerQuestion(
                            java.util.UUID.randomUUID().toString(),
                            topic,
                            difficulty,
                            text,
                            answerField.getText());
                }
                questionRepository.addQuestion(newQuestion);
                model.addElement(newQuestion);
                JOptionPane.showMessageDialog(this, "Question added.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed to add question: " + ex.getMessage());
            }
        });
        form.add(addBtn);

        JPanel ioPanel = new JPanel();
        ioPanel.setOpaque(false);
        JButton importBtn = new JButton("Import CSV");
        importBtn.addActionListener(e -> chooseFile(path -> {
            try {
                CsvQuestionIO.importIntoRepository(path, questionRepository);
                model.clear();
                questionRepository.getAllQuestions().forEach(model::addElement);
                JOptionPane.showMessageDialog(this, "Questions imported.");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Import failed: " + ex.getMessage());
            }
        }));
        JButton exportBtn = new JButton("Export CSV");
        exportBtn.addActionListener(e -> chooseSaveFile(path -> {
            try {
                CsvQuestionIO.exportQuestions(path, questionRepository.getAllQuestions());
                JOptionPane.showMessageDialog(this, "Questions exported to " + path);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage());
            }
        }));
        JButton deleteBtn = new JButton("Delete selected");
        deleteBtn.addActionListener(e -> {
            Question selected = list.getSelectedValue();
            if (selected == null) {
                return;
            }
            questionRepository.removeQuestion(selected.getId());
            model.removeElement(selected);
        });
        ioPanel.add(importBtn);
        ioPanel.add(exportBtn);
        ioPanel.add(deleteBtn);
        form.add(Box.createVerticalStrut(10));
        form.add(ioPanel);
        panel.add(form);
        return panel;
    }

    private JPanel buildTopicTab() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        DefaultListModel<String> model = new DefaultListModel<>();
        questionRepository.getAvailableTopics().forEach(model::addElement);
        JList<String> list = new JList<>(model);
        panel.add(new JScrollPane(list));

        JTextField newTopicField = new JTextField();
        panel.add(labeled("Add new topic", newTopicField));
        JButton addBtn = new JButton("Add");
        addBtn.addActionListener(e -> {
            String topic = newTopicField.getText().trim();
            if (topic.isEmpty()) {
                return;
            }
            questionRepository.addTopic(topic);
            if (!model.contains(topic.toLowerCase())) {
                model.addElement(topic.toLowerCase());
            }
            newTopicField.setText("");
        });
        JButton removeBtn = new JButton("Remove (only if empty)");
        removeBtn.addActionListener(e -> {
            String selected = list.getSelectedValue();
            if (selected == null) {
                return;
            }
            boolean removed = questionRepository.removeTopicIfEmpty(selected);
            if (removed) {
                model.removeElement(selected);
            } else {
                JOptionPane.showMessageDialog(this, "Topic still has questions.");
            }
        });
        JPanel controls = new JPanel();
        controls.setOpaque(false);
        controls.add(addBtn);
        controls.add(removeBtn);
        panel.add(controls);
        return panel;
    }

    private JPanel buildUserTab() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        List<User> users = userManager.getAllUsers();
        javax.swing.JComboBox<User> userBox = new javax.swing.JComboBox<>(users.toArray(new User[0]));
        panel.add(userBox);

        JTextArea statsArea = new JTextArea(10, 40);
        statsArea.setEditable(false);
        panel.add(new JScrollPane(statsArea));

        JButton viewBtn = new JButton("View performance");
        viewBtn.addActionListener(e -> {
            User user = (User) userBox.getSelectedItem();
            if (user == null) {
                return;
            }
            StringBuilder builder = new StringBuilder();
            builder.append("Performance for ").append(user.getUsername()).append("\n");
            user.getPerformanceData().forEach((topic, scores) ->
                    builder.append(topic).append(": ").append(scores).append("\n"));
            builder.append("Sessions: ").append(user.getSessionHistory().size());
            statsArea.setText(builder.toString());
        });

        JButton resetBtn = new JButton("Reset progress");
        resetBtn.addActionListener(e -> {
            User user = (User) userBox.getSelectedItem();
            if (user == null) {
                return;
            }
            userManager.resetUserProgress(user);
            if (persistUsers != null) {
                persistUsers.run();
            }
            JOptionPane.showMessageDialog(this, "Progress reset for " + user.getUsername());
        });

        JButton exportBtn = new JButton("Export CSV");
        exportBtn.addActionListener(e -> {
            User user = (User) userBox.getSelectedItem();
            if (user == null) {
                return;
            }
            chooseSaveFile(path -> {
                try {
                    PerformanceExporter.exportUserPerformance(user, path);
                    JOptionPane.showMessageDialog(this, "Performance exported.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage());
                }
            });
        });

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.add(viewBtn);
        buttons.add(resetBtn);
        buttons.add(exportBtn);
        panel.add(buttons);

        return panel;
    }

    private JPanel labeled(String label, java.awt.Component component) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel lbl = new JLabel(label);
        lbl.setForeground(Color.WHITE);
        panel.add(lbl);
        panel.add(Box.createVerticalStrut(4));
        panel.add(component);
        panel.add(Box.createVerticalStrut(8));
        return panel;
    }

    private interface FileConsumer {
        void accept(Path path) throws Exception;
    }

    private void chooseFile(FileConsumer consumer) {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                consumer.accept(chooser.getSelectedFile().toPath());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        }
    }

    private void chooseSaveFile(FileConsumer consumer) {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                consumer.accept(chooser.getSelectedFile().toPath());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        }
    }
}

