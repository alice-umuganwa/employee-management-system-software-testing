
package com.ems;

import com.ems.database.DatabaseInitializer;
import com.ems.database.AdminDAO;
import com.ems.view.AdminSetupView;
import com.ems.view.LoginView;

import javax.swing.SwingUtilities;

public class App {

    public static void main(String[] args) {

        System.out.println("Starting Employee Management System...");

        // Initialize database tables
        DatabaseInitializer.createTables();

        // Check administrator account
        AdminDAO adminDAO = new AdminDAO();

        SwingUtilities.invokeLater(() -> {

            if (adminDAO.hasAdmin()) {

                System.out.println("Administrator account found.");

                LoginView loginView = new LoginView();
                loginView.setVisible(true);

            } else {

                System.out.println("No administrator account found.");

                AdminSetupView setupView = new AdminSetupView();
                setupView.setVisible(true);
            }
        });
    }
}
