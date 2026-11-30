package com.spas.crss;

import com.spas.crss.ui.DesktopUI;
import com.spas.crss.service.DatabaseManager;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        try {
            DesktopUI desktopUI = new DesktopUI();
            SwingUtilities.invokeLater(desktopUI::start);
        } catch (DatabaseManager.DatabaseException exception) {
            exception.printStackTrace();
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                    null, exception.getMessage(), "CRSS database connection failed",
                    JOptionPane.ERROR_MESSAGE));
        }
    }
}
