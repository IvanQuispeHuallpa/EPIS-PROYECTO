package com.upt.admindesk;

import com.upt.admindesk.ui.LoginFrame;
import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception e) {
            // fallback to default
        }
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
