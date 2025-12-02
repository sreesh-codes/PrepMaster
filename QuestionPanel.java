package com.adaptivetutor.gui;

import com.adaptivetutor.model.MultipleChoiceQuestion;
import com.adaptivetutor.model.Question;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Displays a question centered on a gradient card with MCQ or short-answer input.
 */
public class QuestionPanel extends GradientPanel {

    private final JTextArea questionText = new JTextArea();
    private final JPanel answerContainer = new JPanel();
    private final JPanel optionsPanel = new JPanel();
    private final JTextField shortAnswerField = new JTextField(30);
    private final ButtonGroup optionGroup = new ButtonGroup();
    private final List<JRadioButton> optionButtons = new ArrayList<>();
    private final JButton submitButton = new JButton("Submit answer");
    private Consumer<String> answerHandler;
    private Question currentQuestion;

    public QuestionPanel() {
        super(new Color(0x373b44), new Color(0x4286f4));
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        questionText.setEditable(false);
        questionText.setLineWrap(true);
        questionText.setWrapStyleWord(true);
        questionText.setOpaque(false);
        questionText.setForeground(Color.WHITE);
        questionText.setFont(questionText.getFont().deriveFont(18f));
        questionText.setBorder(BorderFactory.createEmptyBorder(10, 10, 20, 10));

        JScrollPane scroll = new JScrollPane(questionText);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());

        optionsPanel.setOpaque(false);
        optionsPanel.setLayout(new BoxLayout(optionsPanel, BoxLayout.Y_AXIS));
        optionsPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));

        answerContainer.setOpaque(false);
        answerContainer.setLayout(new BoxLayout(answerContainer, BoxLayout.Y_AXIS));
        answerContainer.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
        answerContainer.add(optionsPanel);

        shortAnswerField.setMaximumSize(new Dimension(320, 32));
        shortAnswerField.setAlignmentX(CENTER_ALIGNMENT);
        shortAnswerField.addActionListener(e -> submitAnswer(shortAnswerField.getText()));

        submitButton.setAlignmentX(CENTER_ALIGNMENT);
        submitButton.addActionListener(e -> submitAnswer(collectAnswer()));

        add(scroll);
        add(Box.createVerticalStrut(20));
        add(answerContainer);
        add(Box.createVerticalStrut(10));
        add(submitButton);
    }

    public void setAnswerHandler(Consumer<String> handler) {
        this.answerHandler = handler;
    }

    public Question getQuestion() {
        return currentQuestion;
    }

    public void setQuestion(Question question) {
        this.currentQuestion = question;
        optionGroup.clearSelection();
        optionButtons.clear();
        optionsPanel.removeAll();
        shortAnswerField.setText("");
        answerContainer.removeAll();
        answerContainer.add(optionsPanel);

        if (question == null) {
            questionText.setText("No question available.");
        } else {
            questionText.setText(question.getQuestionText());
        }

        if (question instanceof MultipleChoiceQuestion mcq) {
            List<String> options = mcq.getOptions();
            for (int i = 0; i < options.size(); i++) {
                String label = String.format("%d) %s", i + 1, options.get(i));
                JRadioButton radio = new JRadioButton(label);
                radio.setOpaque(false);
                radio.setForeground(Color.WHITE);
                radio.setAlignmentX(CENTER_ALIGNMENT);
                optionGroup.add(radio);
                optionButtons.add(radio);
                optionsPanel.add(radio);
                optionsPanel.add(Box.createVerticalStrut(6));
            }
            if (options.isEmpty()) {
                optionsPanel.add(centeredLabel("No options available."));
            }
        } else {
            optionsPanel.add(centeredLabel("Provide a short answer below:"));
            answerContainer.add(Box.createVerticalStrut(10));
            answerContainer.add(shortAnswerField);
        }
        revalidate();
        repaint();
    }

    private JLabel centeredLabel(String text) {
        JLabel label = new JLabel(text, JLabel.CENTER);
        label.setForeground(Color.WHITE);
        label.setAlignmentX(CENTER_ALIGNMENT);
        return label;
    }

    private String collectAnswer() {
        if (currentQuestion instanceof MultipleChoiceQuestion) {
            for (int i = 0; i < optionButtons.size(); i++) {
                if (optionButtons.get(i).isSelected()) {
                    return Integer.toString(i + 1);
                }
            }
            return null;
        }
        return shortAnswerField.getText();
    }

    /**
     * Validates and forwards the answer to the registered handler.
     */
    public void submitAnswer(String answer) {
        if (answer == null || answer.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter or select an answer.", "Input Required", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (answerHandler != null) {
            answerHandler.accept(answer.trim());
        }
    }
}
