
package com.ems.controller;

import com.ems.database.AdminDAO;

public class AdminController {

    private final AdminDAO adminDAO;

    public AdminController() {
        adminDAO = new AdminDAO();
    }

    // Create administrator account
    public String createAdmin(String username, String password) {

        if (username == null || username.trim().isEmpty()) {
            return "Username is required.";
        }

        if (password == null || password.length() < 8) {
            return "Password must contain at least 8 characters.";
        }

        boolean created = adminDAO.createAdmin(username, password);

        if (created) {
            return "Administrator account created successfully.";
        }

        return "Unable to create administrator account. "
                + "The username may already exist.";
    }

    // Administrator login
    public String login(String username, String password) {

        if (username == null || username.trim().isEmpty()) {
            return "Please enter your username.";
        }

        if (password == null || password.isEmpty()) {
            return "Please enter your password.";
        }

        return adminDAO.login(username, password);
    }

}
