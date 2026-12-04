package aams;

import aams.ui.LoginFrame;
import aams.service.AuthService;
import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class AamsApplication {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                FlatLightLaf.setup(); 
                UIManager.put("defaultFont", new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 14));
                UIManager.put("Button.arc", 8);
                UIManager.put("Component.arc", 8);
                UIManager.put("Table.rowHeight", 30);
            } catch (Exception ignored) {}

            new LoginFrame(new AuthService()).setVisible(true);
        });
    }
}