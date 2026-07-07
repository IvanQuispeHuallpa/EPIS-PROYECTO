package com.upt.admindesk.ui;

import com.upt.admindesk.api.UsuariosApiClient;
import com.upt.admindesk.model.Usuario;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.ExecutionException;

// ponytail: login minimo — dos campos y un boton
public class LoginFrame extends JFrame {

    private final UsuariosApiClient api = new UsuariosApiClient();
    private JTextField usernameField;
    private JPasswordField passwordField;

    public LoginFrame() {
        setTitle("EPIS Admin — Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 200);
        setLocationRelativeTo(null);
        setResizable(false);
        initComponents();
    }

    private void initComponents() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0; c.gridy = 0; c.gridwidth = 2;
        JLabel title = new JLabel("EPIS — Administracion de Usuarios", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        p.add(title, c);

        c.gridwidth = 1; c.gridy = 1; c.gridx = 0;
        p.add(new JLabel("Usuario:"), c);
        c.gridx = 1;
        usernameField = new JTextField(20);
        usernameField.setText("admin@virtual.upt.pe");
        p.add(usernameField, c);

        c.gridy = 2; c.gridx = 0;
        p.add(new JLabel("Contrasena:"), c);
        c.gridx = 1;
        passwordField = new JPasswordField(20);
        passwordField.setText("123456");
        p.add(passwordField, c);

        c.gridy = 3; c.gridx = 1;
        JButton btn = new JButton("Ingresar");
        btn.addActionListener(e -> login());
        p.add(btn, c);

        add(p);
        getRootPane().setDefaultButton(btn);
    }

    private void login() {
        String u = usernameField.getText().trim();
        String p = new String(passwordField.getPassword());
        if (u.isEmpty() || p.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Ingrese usuario y contrasena");
            return;
        }
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        SwingWorker<Usuario, Void> worker = new SwingWorker<>() {
            @Override
            protected Usuario doInBackground() throws Exception {
                return api.authenticate(u, p);
            }
            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    Usuario user = get();
                    if (user != null) {
                        dispose();
                        new MainFrame(api, user).setVisible(true);
                    } else {
                        JOptionPane.showMessageDialog(LoginFrame.this, "Credenciales invalidas");
                    }
                } catch (InterruptedException | ExecutionException ex) {
                    JOptionPane.showMessageDialog(LoginFrame.this, "Error: " + ex.getCause().getMessage());
                }
            }
        };
        worker.execute();
    }
}
