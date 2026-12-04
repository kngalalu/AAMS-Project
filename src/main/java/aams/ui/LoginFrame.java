package aams.ui;

import aams.service.AuthService;
import aams.model.UserSession;
import javax.swing.*;
import java.awt.*;

public class LoginFrame extends JFrame {
    private final AuthService authService;
    private final JTextField username = new JTextField(18);
    private final JPasswordField password = new JPasswordField(18);

    public LoginFrame(AuthService authService) {
        this.authService = authService;
        setTitle("AAMS | Sign in");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(430, 290);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(7, 7, 7, 7);
        g.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Academic Administration Management System", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2; panel.add(title, g); g.gridwidth = 1;

        g.gridy++; g.gridx = 0; panel.add(new JLabel("Username"), g);
        g.gridx = 1; panel.add(username, g);

        g.gridy++; g.gridx = 0; panel.add(new JLabel("Password"), g);
        g.gridx = 1; panel.add(password, g);

        JButton sign = new JButton("Sign in"), setup = new JButton("Create first administrator");
        g.gridy++; g.gridx = 0; panel.add(sign, g);
        g.gridx = 1; panel.add(setup, g);

        sign.addActionListener(e -> login());
        setup.addActionListener(e -> createAdmin());
        add(panel);

        try {
            setup.setEnabled(!authService.hasAdministrator());
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void login() {
        try {
            UserSession s = authService.login(username.getText().trim(), password.getPassword());
            if (s == null) {
                JOptionPane.showMessageDialog(this, "Invalid username or password.");
                return;
            }
            
            new DashboardFrame(authService, s).setVisible(true);
            dispose();
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void createAdmin() {
        JTextField u = new JTextField(), f = new JTextField(), l = new JTextField(), mail = new JTextField();
        JPasswordField p = new JPasswordField();
        Object[] fields = {"Username", u, "Password (min 10 chars)", p, "First name", f, "Last name", l, "Email", mail};
        
        if (JOptionPane.showConfirmDialog(this, fields, "Create first administrator", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        
        try {
            authService.createFirstAdmin(u.getText().trim(), p.getPassword(), f.getText().trim(), l.getText().trim(), mail.getText().trim());
            JOptionPane.showMessageDialog(this, "Administrator created. You can now sign in.");
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void showError(Exception ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "AAMS", JOptionPane.ERROR_MESSAGE);
    }
}