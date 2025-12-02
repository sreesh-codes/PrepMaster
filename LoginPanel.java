package com.adaptivetutor.gui;

import com.adaptivetutor.model.User;
import com.adaptivetutor.service.UserManager;
import com.adaptivetutor.util.PreferencesUtil;
import com.adaptivetutor.util.UserCsvStore;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Simple login form prompting for a username.
 */
public class LoginPanel extends GradientPanel {

    private final UserManager userManager;
    private final Consumer<User> loginSuccessHandler;
    private final Runnable persistenceHook;
    private final JTextField usernameField = new JTextField(20);

    public LoginPanel(UserManager userManager,
                      Consumer<User> loginSuccessHandler,
                      Runnable persistenceHook) {
        super(new Color(0x1f1c2c), new Color(0x928dab));
        this.userManager = Objects.requireNonNull(userManager, "userManager");
        this.loginSuccessHandler = Objects.requireNonNull(loginSuccessHandler, "loginSuccessHandler");
        this.persistenceHook = persistenceHook;
        init();
    }

    private void init() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(null);

        add(Box.createVerticalStrut(80));
        JLabel title = new JLabel("Adaptive Tutor");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 36f));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(CENTER_ALIGNMENT);
        add(title);

        JLabel subtitle = new JLabel("Personalized learning journeys start here.");
        subtitle.setForeground(new Color(220, 220, 220));
        subtitle.setAlignmentX(CENTER_ALIGNMENT);
        add(subtitle);

        add(Box.createVerticalStrut(40));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        JLabel usernameLabel = new JLabel("Enter your username");
        usernameLabel.setForeground(Color.WHITE);
        String lastUsername = PreferencesUtil.getLastUsername();
        if (!lastUsername.isBlank()) {
            usernameField.setText(lastUsername);
        }
        usernameField.setMaximumSize(new Dimension(280, 32));
        usernameField.setAlignmentX(CENTER_ALIGNMENT);
        usernameLabel.setAlignmentX(CENTER_ALIGNMENT);
        form.add(usernameLabel);
        form.add(Box.createVerticalStrut(8));
        form.add(usernameField);
        form.add(Box.createVerticalStrut(12));

        JButton loginButton = new JButton("Login");
        loginButton.setAlignmentX(CENTER_ALIGNMENT);
        loginButton.addActionListener(e -> login());
        form.add(loginButton);

        JButton registerButton = new JButton("Need an account? Register");
        registerButton.setAlignmentX(CENTER_ALIGNMENT);
        registerButton.setBorderPainted(false);
        registerButton.setContentAreaFilled(false);
        registerButton.setForeground(new Color(230, 230, 255));
        registerButton.addActionListener(e -> {
            String username = JOptionPane.showInputDialog(this, "Choose a username:");
            if (username == null) {
                return;
            }
            String email = JOptionPane.showInputDialog(this, "Enter email address:");
            if (email == null) {
                return;
            }
            registerNewUser(username.trim(), email.trim());
        });
        form.add(Box.createVerticalStrut(8));
        form.add(registerButton);

        form.setAlignmentX(CENTER_ALIGNMENT);
        add(form);
        add(Box.createVerticalGlue());
    }

    /**
     * Validates the credentials and logs the user in via UserManager.
     */
    public void login() {
        String username = usernameField.getText();
        if (username == null || username.isBlank()) {
            JOptionPane.showMessageDialog(this, "Username cannot be blank.", "Login Failed", JOptionPane.WARNING_MESSAGE);
            return;
        }
        User user = userManager.findUser(username.trim());
        if (user == null) {
            JOptionPane.showMessageDialog(this, "User not found. Please register.", "Login Failed", JOptionPane.WARNING_MESSAGE);
            return;
        }
        PreferencesUtil.rememberUsername(user.getUsername());
        loginSuccessHandler.accept(user);
    }

    /**
     * Registers a new user and notifies the user via dialog.
     */
    public void registerNewUser(String username, String email) {
        try {
            User user = userManager.registerUser(username, email);
            JOptionPane.showMessageDialog(this, "User created: " + user.getUsername(), "Success", JOptionPane.INFORMATION_MESSAGE);
            UserCsvStore.saveUsers(userManager.getAllUsers());
            if (persistenceHook != null) {
                persistenceHook.run();
            }
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Registration Failed", JOptionPane.ERROR_MESSAGE);
        }
    }
}
