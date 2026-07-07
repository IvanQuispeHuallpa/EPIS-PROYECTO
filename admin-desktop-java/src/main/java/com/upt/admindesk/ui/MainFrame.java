package com.upt.admindesk.ui;

import com.upt.admindesk.api.UsuariosApiClient;
import com.upt.admindesk.model.Usuario;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.List;
import java.util.concurrent.ExecutionException;

// ponytail: CRUD completo en un solo frame — JTable + botones + formulario en dialogo
public class MainFrame extends JFrame {

    private final UsuariosApiClient api;
    private final JTable table;
    private final DefaultTableModel model;
    private Usuario currentUser;

    public MainFrame(UsuariosApiClient api, Usuario currentUser) {
        this.api = api;
        this.currentUser = currentUser;
        setTitle("EPIS Admin — " + currentUser.nombre() + " " + currentUser.apellidos());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 600);
        setLocationRelativeTo(null);

        model = new DefaultTableModel(new String[]{
            "ID", "Nombres", "Apellidos", "Email", "Rol", "DNI", "Telefono", "Cod. Alumno", "Activo"
        }, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(24);

        JToolBar tb = new JToolBar();
        tb.add(createBtn("Nuevo", this::nuevo));
        tb.add(createBtn("Editar", this::editar));
        tb.add(createBtn("Eliminar", this::eliminar));
        tb.add(createBtn("Activar/Desactivar", this::toggle));
        tb.addSeparator();
        tb.add(createBtn("Refrescar", this::cargar));
        tb.addSeparator();
        JLabel lbl = new JLabel("  Conectado: " + currentUser.email());
        lbl.setForeground(Color.GRAY);
        tb.add(lbl);

        add(tb, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        cargar();
    }

    private JButton createBtn(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        return b;
    }

    private void cargar() {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<List<Usuario>, Void>() {
            protected List<Usuario> doInBackground() throws Exception {
                return api.listAll();
            }
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    List<Usuario> list = get();
                    model.setRowCount(0);
                    for (Usuario u : list) {
                        model.addRow(new Object[]{
                            u.id(), u.nombre(), u.apellidos(), u.email(),
                            u.tipoUsuario(), u.documento(), u.telefono(),
                            u.codigoAlumno() != null ? u.codigoAlumno() : "",
                            Boolean.TRUE.equals(u.activo()) ? "Si" : "No"
                        });
                    }
                } catch (InterruptedException | ExecutionException ex) {
                    JOptionPane.showMessageDialog(MainFrame.this, "Error al cargar: " + ex.getCause().getMessage());
                }
            }
        }.execute();
    }

    private Long selectedId() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Seleccione un usuario"); return null; }
        return (Long) model.getValueAt(table.convertRowIndexToModel(row), 0);
    }

    private String pendingUsername;
    private String pendingPassword;

    private void nuevo() {
        pendingUsername = null;
        pendingPassword = null;
        Usuario u = showForm(null);
        if (u == null) return;
        final String uname = pendingUsername;
        final String pwd = pendingPassword;
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Void, Void>() {
            protected Void doInBackground() throws Exception {
                api.create(u, uname, pwd);
                return null;
            }
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                cargar();
            }
        }.execute();
    }

    private void editar() {
        Long id = selectedId();
        if (id == null) return;
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Usuario, Void>() {
            protected Usuario doInBackground() throws Exception {
                return api.getById(id);
            }
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    Usuario u = get();
                    if (u == null) return;
                    Usuario modified = showForm(u);
                    if (modified == null) return;
                    setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
                    new SwingWorker<Void, Void>() {
                        protected Void doInBackground() throws Exception {
                            api.update(id, modified, null, null);
                            return null;
                        }
                        protected void done() {
                            setCursor(Cursor.getDefaultCursor());
                            cargar();
                        }
                    }.execute();
                } catch (InterruptedException | ExecutionException ex) {
                    JOptionPane.showMessageDialog(MainFrame.this, "Error: " + ex.getCause().getMessage());
                }
            }
        }.execute();
    }

    private void eliminar() {
        Long id = selectedId();
        if (id == null) return;
        if (JOptionPane.showConfirmDialog(this, "Eliminar usuario?") != JOptionPane.YES_OPTION) return;
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Boolean, Void>() {
            protected Boolean doInBackground() throws Exception {
                return api.delete(id);
            }
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                cargar();
            }
        }.execute();
    }

    private void toggle() {
        Long id = selectedId();
        if (id == null) return;
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Boolean, Void>() {
            protected Boolean doInBackground() throws Exception {
                return api.toggleLogin(id);
            }
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                cargar();
            }
        }.execute();
    }

    // --- Formulario simple en JDialog ---

    private Usuario showForm(Usuario existing) {
        JDialog d = new JDialog(this, existing == null ? "Nuevo Usuario" : "Editar Usuario", true);
        d.setSize(450, 460);
        d.setLocationRelativeTo(this);
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 3, 3, 3);
        c.fill = GridBagConstraints.HORIZONTAL;

        boolean editing = existing != null;

        JTextField nombreF = new JTextField(editing ? nullable(existing.nombre()) : "", 25);
        JTextField apellidosF = new JTextField(editing ? nullable(existing.apellidos()) : "", 25);
        JTextField dniF = new JTextField(editing ? nullable(existing.documento()) : "", 25);
        JTextField telF = new JTextField(editing ? nullable(existing.telefono()) : "", 25);
        JTextField emailF = new JTextField(editing ? nullable(existing.email()) : "", 25);
        JTextField codigoF = new JTextField(editing ? nullable(existing.codigoAlumno()) : "", 25);
        JComboBox<String> rolCB = new JComboBox<>(new String[]{"ADMIN", "ALUMNO", "DOCENTE", "TUTOR"});
        if (editing) rolCB.setSelectedItem(existing.tipoUsuario());

        Object[][] rows = {
            {"Nombres:", nombreF}, {"Apellidos:", apellidosF},
            {"DNI (8 dig.):", dniF}, {"Telefono (9 dig.):", telF},
            {"Email (@upt.pe):", emailF}, {"Cod. Alumno:", codigoF},
            {"Rol:", rolCB}
        };
        int rowCount = 7;
        JTextField usernameF = null;
        JPasswordField passF = null;
        if (!editing) {
            usernameF = new JTextField(25);
            passF = new JPasswordField(25);
            passF.setText("12345678");
            rows = new Object[][]{
                {"Nombres:", nombreF}, {"Apellidos:", apellidosF},
                {"DNI (8 dig.):", dniF}, {"Telefono (9 dig.):", telF},
                {"Email (@upt.pe):", emailF}, {"Cod. Alumno:", codigoF},
                {"Rol:", rolCB},
                {"Username (email):", usernameF},
                {"Contrasena:", passF}
            };
            rowCount = 9;
        }
        final JTextField fUsername = usernameF;
        final JPasswordField fPass = passF;
        for (int i = 0; i < rowCount; i++) {
            c.gridy = i; c.gridx = 0;
            p.add(new JLabel((String) rows[i][0]), c);
            c.gridx = 1;
            p.add((Component) rows[i][1], c);
        }

        JButton saveBtn = new JButton("Guardar");
        JButton cancelBtn = new JButton("Cancelar");
        JPanel btnP = new JPanel();
        btnP.add(saveBtn); btnP.add(cancelBtn);
        c.gridy = rowCount; c.gridx = 0; c.gridwidth = 2;
        p.add(btnP, c);

        final Usuario[] result = new Usuario[1];
        d.add(p);
        saveBtn.addActionListener(e -> {
            String nombre = nombreF.getText().trim();
            String apellidos = apellidosF.getText().trim();
            String documento = dniF.getText().trim();
            String telefono = telF.getText().trim();
            String email = emailF.getText().trim();
            String codigo = codigoF.getText().trim();
            String rol = (String) rolCB.getSelectedItem();

            if (nombre.length() < 2 || apellidos.length() < 2) {
                JOptionPane.showMessageDialog(d, "Nombre y apellidos: minimo 2 caracteres"); return;
            }
            if (!documento.matches("\\d{8}")) { JOptionPane.showMessageDialog(d, "DNI: 8 digitos"); return; }
            if (!telefono.matches("\\d{9}")) { JOptionPane.showMessageDialog(d, "Telefono: 9 digitos"); return; }
            if (!email.contains("@")) { JOptionPane.showMessageDialog(d, "Email invalido"); return; }
            if ("ALUMNO".equals(rol) && (codigo.isEmpty() || !codigo.matches("\\d{10}"))) {
                JOptionPane.showMessageDialog(d, "Codigo alumno: 10 digitos"); return;
            }
            if (fUsername != null) {
                String uname = fUsername.getText().trim();
                String pwd = new String(fPass.getPassword());
                if (!uname.contains("@")) { JOptionPane.showMessageDialog(d, "Username debe ser un email"); return; }
                if (pwd.length() < 8) { JOptionPane.showMessageDialog(d, "Contrasena: minimo 8 caracteres"); return; }
            }

            Usuario u = new Usuario(
                editing ? existing.id() : null,
                nombre, apellidos, email, rol, documento, telefono,
                "ALUMNO".equals(rol) ? codigo : null, null
            );
            result[0] = u;

            if (fUsername != null) {
                pendingUsername = fUsername.getText().trim();
                pendingPassword = new String(fPass.getPassword());
            }
            d.dispose();
        });
        cancelBtn.addActionListener(e -> d.dispose());
        d.setVisible(true);
        return result[0];
    }

    private static String nullable(String s) { return s == null ? "" : s; }
}
