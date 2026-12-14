package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

import services.Authentication;

/** Provides employee sign-in and manager-authorized password recovery. */
public class EmployeeLoginView extends JPanel {
    private Authentication authentication;
    private final Runnable loginAction;
    private final JTextField usernameField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JLabel messageLabel = DesignHelper.createLabel(
            "Sign in with your employee account.",
            DesignHelper.normalFont(),
            DesignHelper.LIGHT_BROWN
    );

    public EmployeeLoginView(Runnable backAction, Runnable loginAction) {
        this.loginAction = loginAction;
        setLayout(new BorderLayout());
        setBackground(DesignHelper.DARK_BROWN);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(DesignHelper.BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(DesignHelper.GOLD, 1, true),
                new EmptyBorder(30, 36, 30, 36)
        ));
        card.setPreferredSize(new Dimension(430, 440));

        JLabel title = DesignHelper.createLabel(
                "Employee Login",
                DesignHelper.titleFont(),
                DesignHelper.BROWN
        );
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel subtitle = DesignHelper.createLabel(
                "Sign in to access management.",
                DesignHelper.normalFont(),
                DesignHelper.LIGHT_BROWN
        );
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        usernameField.setFont(DesignHelper.normalFont());
        passwordField.setFont(DesignHelper.normalFont());
        messageLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 7));
        form.setOpaque(false);
        form.add(DesignHelper.createLabel(
                "Username", DesignHelper.normalFont(), DesignHelper.BROWN
        ));
        form.add(usernameField);
        form.add(DesignHelper.createLabel(
                "Password", DesignHelper.normalFont(), DesignHelper.BROWN
        ));
        form.add(passwordField);

        JButton signInButton = DesignHelper.createButton("Sign In");
        signInButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        signInButton.addActionListener(e -> signIn());
        passwordField.addActionListener(e -> signIn());

        JButton forgotButton = new JButton("Forgot password?");
        forgotButton.setFont(DesignHelper.smallFont());
        forgotButton.setForeground(DesignHelper.LIGHT_BROWN);
        forgotButton.setBorderPainted(false);
        forgotButton.setContentAreaFilled(false);
        forgotButton.setFocusPainted(false);
        forgotButton.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        forgotButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        forgotButton.addActionListener(e -> recoverPassword());

        JButton backButton = DesignHelper.createButton("Back to Home");
        backButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        backButton.addActionListener(e -> backAction.run());

        card.add(title);
        card.add(Box.createVerticalStrut(8));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(24));
        card.add(form);
        card.add(Box.createVerticalStrut(12));
        card.add(messageLabel);
        card.add(Box.createVerticalStrut(12));
        card.add(signInButton);
        card.add(Box.createVerticalStrut(4));
        card.add(forgotButton);
        card.add(Box.createVerticalStrut(14));
        card.add(backButton);

        JPanel center = new JPanel(new java.awt.GridBagLayout());
        center.setOpaque(false);
        center.add(card);
        add(center, BorderLayout.CENTER);
    }

    private void signIn() {
        String username = usernameField.getText().trim();
        char[] password = passwordField.getPassword();
        try {
            Authentication accounts = authentication();
            accounts.reloadStaffAccounts();
            if (accounts.validateLogin(username, password)) {
                passwordField.setText("");
                messageLabel.setText(" ");
                loginAction.run();
            } else {
                messageLabel.setForeground(new Color(150, 45, 35));
                messageLabel.setText("Username or password is incorrect.");
            }
        } catch (RuntimeException e) {
            messageLabel.setForeground(new Color(150, 45, 35));
            messageLabel.setText("Could not verify account: " + e.getMessage());
        } finally {
            Arrays.fill(password, '\0');
            passwordField.setText("");
        }
    }

    private void recoverPassword() {
        Authentication accounts;
        try {
            accounts = authentication();
            accounts.reloadStaffAccounts();
        } catch (RuntimeException e) {
            showError("Could not load employee accounts: " + e.getMessage());
            return;
        }

        String username = usernameField.getText().trim();
        if (username.isEmpty()) {
            username = JOptionPane.showInputDialog(
                    this, "Enter your employee username:", "Forgot Password",
                    JOptionPane.QUESTION_MESSAGE
            );
            if (username == null) {
                return;
            }
            username = username.trim();
            usernameField.setText(username);
        }
        if (accounts.getStaff(username) == null) {
            showError("No employee account matches that username.");
            return;
        }

        if (!authorizeManager()) {
            return;
        }

        JPasswordField newPasswordField = new JPasswordField(20);
        JPasswordField confirmationField = new JPasswordField(20);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("New employee password:"));
        form.add(newPasswordField);
        form.add(new JLabel("Confirm password:"));
        form.add(confirmationField);

        int result = JOptionPane.showConfirmDialog(
                this, form, "Reset Employee Password",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        char[] password = newPasswordField.getPassword();
        char[] confirmation = confirmationField.getPassword();
        try {
            if (password.length == 0) {
                throw new IllegalArgumentException("Enter a new password.");
            }
            if (!Arrays.equals(password, confirmation)) {
                throw new IllegalArgumentException("The passwords do not match.");
            }
            accounts.updateStaffPassword(username, password);
            messageLabel.setForeground(DesignHelper.LIGHT_BROWN);
            messageLabel.setText("Password updated. You can now sign in.");
            JOptionPane.showMessageDialog(
                    this, "Employee password saved to data/accounts.txt.",
                    "Password Updated", JOptionPane.INFORMATION_MESSAGE
            );
        } catch (RuntimeException e) {
            showError("Could not update password: " + e.getMessage());
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
            newPasswordField.setText("");
            confirmationField.setText("");
        }
    }

    private boolean authorizeManager() {
        Authentication accounts = authentication();
        if (!accounts.hasManagerPassword()) {
            return setInitialManagerPassword();
        }

        JPasswordField passwordField = new JPasswordField(20);
        int result = JOptionPane.showConfirmDialog(
                this,
                new Object[]{"Enter the manager password:", passwordField},
                "Manager Authorization",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) {
            return false;
        }

        char[] password = passwordField.getPassword();
        try {
            if (!authentication().validateManagerPassword(password)) {
                showError("Manager password is incorrect.");
                return false;
            }
            return true;
        } catch (RuntimeException e) {
            showError("Could not verify manager password: " + e.getMessage());
            return false;
        } finally {
            Arrays.fill(password, '\0');
            passwordField.setText("");
        }
    }

    private boolean setInitialManagerPassword() {
        JPasswordField passwordField = new JPasswordField(20);
        JPasswordField confirmationField = new JPasswordField(20);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Create manager password (8+ characters):"));
        form.add(passwordField);
        form.add(new JLabel("Confirm manager password:"));
        form.add(confirmationField);

        int result = JOptionPane.showConfirmDialog(
                this, form, "Set Up Manager Password",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) {
            return false;
        }

        char[] password = passwordField.getPassword();
        char[] confirmation = confirmationField.getPassword();
        try {
            if (!Arrays.equals(password, confirmation)) {
                showError("The manager passwords do not match.");
                return false;
            }
            authentication().setManagerPassword(password);
            JOptionPane.showMessageDialog(
                    this, "Manager password created. Continue to reset the employee password.",
                    "Manager Password Set", JOptionPane.INFORMATION_MESSAGE
            );
            return true;
        } catch (RuntimeException e) {
            showError("Could not set manager password: " + e.getMessage());
            return false;
        } finally {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmation, '\0');
            passwordField.setText("");
            confirmationField.setText("");
        }
    }

    private void showError(String message) {
        messageLabel.setForeground(new Color(150, 45, 35));
        messageLabel.setText(message);
        JOptionPane.showMessageDialog(
                this, message, "Password Recovery", JOptionPane.ERROR_MESSAGE
        );
    }

    private Authentication authentication() {
        if (authentication == null) {
            authentication = new Authentication();
        }
        return authentication;
    }
}
