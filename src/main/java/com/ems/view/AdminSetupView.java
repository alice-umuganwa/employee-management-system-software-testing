
package com.ems.view;

import com.ems.controller.AdminController;
import com.ems.database.AdminDAO;

import javax.swing.*;
import java.awt.*;

public class AdminSetupView extends JFrame {

    private JTextField usernameField;
    private JPasswordField passwordField;
    private JPasswordField confirmPasswordField;

    private final AdminController adminController;
    private final AdminDAO adminDAO;

    public AdminSetupView() {

        adminController = new AdminController();
        adminDAO = new AdminDAO();

        setTitle("Employee Management System - Administrator Setup");
        setSize(450, 400);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        createInterface();
    }

    private void createInterface() {

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(
            BorderFactory.createEmptyBorder(25, 35, 25, 35)
        );

        JLabel title = new JLabel(
            "CREATE ADMINISTRATOR ACCOUNT",
            SwingConstants.CENTER
        );

        title.setFont(new Font("Arial", Font.BOLD, 17));

        JPanel formPanel = new JPanel(new GridLayout(6, 1, 8, 8));

        usernameField = new JTextField();
        passwordField = new JPasswordField();
        confirmPasswordField = new JPasswordField();

        formPanel.add(new JLabel("Username:"));
        formPanel.add(usernameField);

        formPanel.add(new JLabel("Password (minimum 8 characters):"));
        formPanel.add(passwordField);

        formPanel.add(new JLabel("Confirm Password:"));
        formPanel.add(confirmPasswordField);

        JButton createButton = new JButton("CREATE ACCOUNT");

        createButton.addActionListener(e -> createAdmin());

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(createButton);

        mainPanel.add(title, BorderLayout.NORTH);
        mainPanel.add(formPanel, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private void createAdmin() {

        if (adminDAO.hasAdmin()) {
            JOptionPane.showMessageDialog(
                this,
                "An administrator account already exists.",
                "Setup Unavailable",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirmPassword =
            new String(confirmPasswordField.getPassword());

        if (!password.equals(confirmPassword)) {
            JOptionPane.showMessageDialog(
                this,
                "Passwords do not match."
            );
            return;
        }

        String result = adminController.createAdmin(username, password);

        if (result.equals("Administrator account created successfully.")) {

            JOptionPane.showMessageDialog(
                this,
                result,
                "Success",
                JOptionPane.INFORMATION_MESSAGE
            );

            new LoginView().setVisible(true);
            dispose();

        } else {

            JOptionPane.showMessageDialog(
                this,
                result,
                "Registration Failed",
                JOptionPane.WARNING_MESSAGE
            );
        }
    }
}

