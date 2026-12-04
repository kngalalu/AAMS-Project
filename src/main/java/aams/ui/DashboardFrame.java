package aams.ui;

import aams.model.UserSession;
import aams.model.StudentDTO;
import aams.service.*;
import aams.dao.ReportDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import java.awt.*;
import java.util.List;

public class DashboardFrame extends JFrame {
    private final AuthService authService; 
    private final UserSession session;
    private final ReportDAO reportDAO = new ReportDAO();
    
    private final StudentService studentService = new StudentService();
    private final GradingService gradingService = new GradingService();
    private final ManagementService mgmtService = new ManagementService();

    private final JTabbedPane tabs = new JTabbedPane();
    private final java.util.Map<JTable, DataSource> tableSources = new java.util.LinkedHashMap<>();
    private final java.util.Map<JTable, String[]> tableColumns = new java.util.LinkedHashMap<>();

    private final java.util.Map<JTable, TableRowSorter<DefaultTableModel>> tableSorters = new java.util.LinkedHashMap<>();

    public DashboardFrame(AuthService authService, UserSession session) {
        this.authService = authService;
        this.session = session;
        setTitle("AAMS | " + session.username() + " (" + session.roleName() + ")");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1150, 700);
        setLocationRelativeTo(null);

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(31, 56, 100)); 
        headerPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        JLabel title = new JLabel("AAMS Dashboard");
        title.setForeground(Color.WHITE); title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        JLabel userInfo = new JLabel(session.username() + " • " + session.roleName());
        userInfo.setForeground(new Color(200, 210, 230)); userInfo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        headerPanel.add(title, BorderLayout.WEST); headerPanel.add(userInfo, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

        if (session.roleName().equals("ADMINISTRATOR")) {
            tabs.addTab("Home Overview", overviewPanel());
            tabs.addTab("Students", studentsPanel());
            tabs.addTab("Lecturers", lecturersPanel());
            tabs.addTab("Courses", coursesPanel());
            tabs.addTab("Semesters", semestersPanel());
        }
        if (session.roleName().equals("STUDENT")) tabs.addTab("Course Registration", registrationPanel());
        if (session.roleName().equals("LECTURER")) tabs.addTab("Grade Entry", gradePanel());
        tabs.addTab("Reports", reportsPanel());
        tabs.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(tabs, BorderLayout.CENTER);

        JButton changePwd = new JButton("Change Password");
        changePwd.addActionListener(e -> {
            JPasswordField oldP = new JPasswordField(), newP = new JPasswordField();
            JPanel form = createForm(new String[]{"Current Password", "New Password"}, new JComponent[]{oldP, newP});
            if (JOptionPane.showConfirmDialog(this, form, "Change Password", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                try {
                    authService.changePassword(session, new String(oldP.getPassword()), new String(newP.getPassword()));
                    JOptionPane.showMessageDialog(this, "Password updated successfully!");
                } catch (Exception ex) { error(ex); }
            }
        });

        JButton logout = new JButton("Log out");
        logout.setBackground(new Color(169, 74, 47)); logout.setForeground(Color.WHITE); logout.setFont(new Font("Segoe UI", Font.BOLD, 13));
        logout.addActionListener(e -> { new LoginFrame(this.authService).setVisible(true); dispose(); });
        
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        bottom.add(changePwd); bottom.add(logout);
        add(bottom, BorderLayout.SOUTH);
    }

    private JPanel overviewPanel() {
        JPanel p = new JPanel(new GridLayout(1, 3, 20, 20));
        p.setBorder(BorderFactory.createEmptyBorder(50, 50, 50, 50));
        try {
            int students = reportDAO.students().size();
            int courses = reportDAO.courses().size();
            int enrolments = reportDAO.report(session).size();
            p.add(createStatCard("Total Students", String.valueOf(students), new Color(41, 128, 185)));
            p.add(createStatCard("Active Courses", String.valueOf(courses), new Color(39, 174, 96)));
            p.add(createStatCard("Total Enrolments", String.valueOf(enrolments), new Color(142, 68, 173)));
        } catch (Exception ex) { error(ex); }
        return p;
    }

    private JPanel createStatCard(String title, String value, Color bg) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(bg); card.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel titleLabel = new JLabel(title); titleLabel.setForeground(Color.WHITE); titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18)); titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel valueLabel = new JLabel(value); valueLabel.setForeground(Color.WHITE); valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 48)); valueLabel.setHorizontalAlignment(SwingConstants.CENTER);
        card.add(titleLabel, BorderLayout.NORTH); card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel studentsPanel() {
        JPanel p = createBasePanel();
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));

        JButton add = new JButton("Create Student");
        JButton update = new JButton("Update Selected");
        JButton delete = new JButton("Delete Selected");
        

        add.addActionListener(e -> {
            JTextField u = new JTextField(), f = new JTextField(), l = new JTextField(), m = new JTextField(); JPasswordField pw = new JPasswordField();
            JPanel form = createForm(new String[]{"Username", "Password", "First Name", "Last Name", "Email"}, new JComponent[]{u, pw, f, l, m});
            if (JOptionPane.showConfirmDialog(this, form, "Create Student Account", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                try {
                    StudentDTO dto = new StudentDTO(); dto.setUsername(u.getText().trim()); dto.setPassword(new String(pw.getPassword()));
                    dto.setFirstName(f.getText().trim()); dto.setLastName(l.getText().trim()); dto.setEmail(m.getText().trim());
                    studentService.createStudentProfile(dto, session); refreshAll();
                } catch (Exception ex) { error(ex); }
            }
        });

        update.addActionListener(e -> {
            JTable table = getTableFromPanel(p);
            if (table == null || table.getSelectedRow() == -1) {
                JOptionPane.showMessageDialog(this, "Please select a student to update.");
                return;
            }
            try {
                int studentId = Integer.parseInt(table.getValueAt(table.getSelectedRow(), 0).toString());
                String currentFirst = table.getValueAt(table.getSelectedRow(), 2).toString();
                String currentLast = table.getValueAt(table.getSelectedRow(), 3).toString();
                String currentEmail = table.getValueAt(table.getSelectedRow(), 4).toString();

                JTextField f = new JTextField(currentFirst), l = new JTextField(currentLast), m = new JTextField(currentEmail);
                JPanel form = createForm(new String[]{"First Name", "Last Name", "Email"}, new JComponent[]{f, l, m});

                if (JOptionPane.showConfirmDialog(this, form, "Update Student Details", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                    mgmtService.updateStudent(session, studentId, f.getText().trim(), l.getText().trim(), m.getText().trim());
                    JOptionPane.showMessageDialog(this, "Student updated successfully!");
                    refreshAll();
                }
            } catch (Exception ex) { error(ex); }
        });

        delete.addActionListener(e -> deleteAction(p, "student", 5, id -> mgmtService.deleteStudent(session, id)));
        actions.add(add); 
        actions.add(update);
        actions.add(delete);
        p.add(actions, BorderLayout.NORTH);
        p.add(tablePanel(() -> reportDAO.students(), new String[]{"DB ID", "Student No.", "First Name", "Last Name", "Email", "User ID"}), BorderLayout.CENTER);
        return p;
    }

    private JPanel lecturersPanel() {
        JPanel p = createBasePanel();
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        
        JButton add = new JButton("Create Lecturer");
        JButton update = new JButton("Update Selected");
        JButton delete = new JButton("Delete Selected");

        add.addActionListener(e -> {
            JTextField u = new JTextField(), f = new JTextField(), l = new JTextField(), m = new JTextField(), d = new JTextField(); JPasswordField pw = new JPasswordField();
            JPanel form = createForm(new String[]{"Username", "Password", "First Name", "Last Name", "Email", "Department"}, new JComponent[]{u, pw, f, l, m, d});
            if (JOptionPane.showConfirmDialog(this, form, "Create Lecturer Account", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                try {
                    mgmtService.createLecturer(session, u.getText().trim(), new String(pw.getPassword()), f.getText().trim(), l.getText().trim(), m.getText().trim(), d.getText().trim()); 
                    refreshAll();
                } catch (Exception ex) { error(ex); }
            }
        });

        update.addActionListener(e -> {
            JTable table = getTableFromPanel(p);
            if (table == null || table.getSelectedRow() == -1) {
                JOptionPane.showMessageDialog(this, "Please select a lecturer to update.");
                return;
            }
            try {
                int staffId = Integer.parseInt(table.getValueAt(table.getSelectedRow(), 0).toString());
                String currentName = table.getValueAt(table.getSelectedRow(), 2).toString();
                String currentDept = table.getValueAt(table.getSelectedRow(), 3).toString();

                String[] nameParts = currentName.split(" ", 2);
                String currentFirst = nameParts[0];
                String currentLast = nameParts.length > 1 ? nameParts[1] : "";

                JTextField f = new JTextField(currentFirst), l = new JTextField(currentLast), m = new JTextField(), d = new JTextField(currentDept);
                JPanel form = createForm(new String[]{"First Name", "Last Name", "Email (required)", "Department"}, new JComponent[]{f, l, m, d});

                if (JOptionPane.showConfirmDialog(this, form, "Update Lecturer Details", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                    mgmtService.updateLecturer(session, staffId, f.getText().trim(), l.getText().trim(), m.getText().trim(), d.getText().trim());
                    JOptionPane.showMessageDialog(this, "Lecturer updated successfully!");
                    refreshAll();
                }
            } catch (Exception ex) { error(ex); }
        });

        delete.addActionListener(e -> deleteAction(p, "lecturer", 4, id -> mgmtService.deleteLecturer(session, id)));
        
        actions.add(add); actions.add(update); actions.add(delete);
        p.add(actions, BorderLayout.NORTH);
        
        p.add(tablePanel(() -> reportDAO.lecturers(), new String[]{"Staff ID", "Staff No.", "Name", "Department", "User ID"}), BorderLayout.CENTER);
        
        return p;
    }

    private JPanel coursesPanel() {
        JPanel p = createBasePanel();
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton add = new JButton("Add Course"), update = new JButton("Update Selected"), delete = new JButton("Delete Selected");

        java.util.function.Supplier<JComboBox<String>> createLecturerDropdown = () -> {
            JComboBox<String> combo = new JComboBox<>();
            combo.addItem("-1 - Unassigned");
            try { for (java.util.Map.Entry<Integer, String> entry : reportDAO.getLecturerMap().entrySet()) combo.addItem(entry.getKey() + " - " + entry.getValue()); } catch (Exception ex) { error(ex); }
            return combo;
        };

        add.addActionListener(e -> {
            JTextField c = new JTextField(), n = new JTextField(), cr = new JTextField("12"); JComboBox<String> staffCombo = createLecturerDropdown.get();
            JPanel form = createForm(new String[]{"Course Code", "Course Name", "Credits", "Assign Lecturer"}, new JComponent[]{c, n, cr, staffCombo});
            if (JOptionPane.showConfirmDialog(this, form, "Add Course", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                try {
                    int staffId = Integer.parseInt(staffCombo.getSelectedItem().toString().split(" - ")[0]);
                    mgmtService.createCourse(session, c.getText().trim(), n.getText().trim(), Integer.parseInt(cr.getText().trim()), (staffId == -1) ? null : staffId); refreshAll();
                } catch (Exception ex) { error(ex); }
            }
        });

        update.addActionListener(e -> {
            JTable table = getTableFromPanel(p);
            if (table == null || table.getSelectedRow() == -1) return;
            try {
                int courseId = Integer.parseInt(table.getValueAt(table.getSelectedRow(), 0).toString());
                String currentCode = table.getValueAt(table.getSelectedRow(), 1).toString(), currentName = table.getValueAt(table.getSelectedRow(), 2).toString(), currentCredits = table.getValueAt(table.getSelectedRow(), 3).toString(), currentLecturer = table.getValueAt(table.getSelectedRow(), 4).toString();
                JTextField c = new JTextField(currentCode), n = new JTextField(currentName), cr = new JTextField(currentCredits); JComboBox<String> staffCombo = createLecturerDropdown.get();
                for (int i = 0; i < staffCombo.getItemCount(); i++) if (staffCombo.getItemAt(i).endsWith(" - " + currentLecturer)) { staffCombo.setSelectedIndex(i); break; }
                JPanel form = createForm(new String[]{"Course Code", "Course Name", "Credits", "Assign Lecturer"}, new JComponent[]{c, n, cr, staffCombo});
                if (JOptionPane.showConfirmDialog(this, form, "Update Course", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                    int staffId = Integer.parseInt(staffCombo.getSelectedItem().toString().split(" - ")[0]);
                    mgmtService.updateCourse(session, courseId, c.getText().trim(), n.getText().trim(), Integer.parseInt(cr.getText().trim()), (staffId == -1) ? null : staffId); refreshAll();
                }
            } catch (Exception ex) { error(ex); }
        });

        delete.addActionListener(e -> deleteAction(p, "course", 0, id -> mgmtService.deleteCourse(session, id)));
        actions.add(add); actions.add(update); actions.add(delete);
        p.add(actions, BorderLayout.NORTH);
        p.add(tablePanel(() -> reportDAO.courses(), new String[]{"Course ID", "Code", "Course", "Credits", "Lecturer"}), BorderLayout.CENTER);
        return p;
    }

    private JPanel semestersPanel() {
        JPanel p = createBasePanel();
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton add = new JButton("Create Semester"), close = new JButton("Close Semester"), rollover = new JButton("Rollover Enrolments");
        
        add.addActionListener(e -> {
            JTextField y = new JTextField("2026"), t = new JTextField("Semester 2");
            JPanel form = createForm(new String[]{"Year", "Term"}, new JComponent[]{y, t});
            if (JOptionPane.showConfirmDialog(this, form, "New Semester", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                try { mgmtService.createSemester(session, Integer.parseInt(y.getText().trim()), t.getText().trim()); refreshAll(); } catch (Exception ex) { error(ex); }
            }
        });
        
        close.addActionListener(e -> {
            JTable table = getTableFromPanel(p);
            if (table == null || table.getSelectedRow() == -1) return;
            try { mgmtService.closeSemester(session, Integer.parseInt(table.getValueAt(table.getSelectedRow(), 0).toString())); refreshAll(); } catch (Exception ex) { error(ex); }
        });

        rollover.addActionListener(e -> {
            try {
                java.util.List<Object[]> sems = reportDAO.semesters();
                if (sems.size() < 2) { JOptionPane.showMessageDialog(this, "Need two semesters to rollover."); return; }
                JComboBox<String> sourceCombo = new JComboBox<>(), targetCombo = new JComboBox<>();
                for (Object[] row : sems) { String item = row[0] + " - " + row[1] + " " + row[2] + " (" + row[3] + ")"; sourceCombo.addItem(item); targetCombo.addItem(item); }
                JPanel form = createForm(new String[]{"Source", "Target"}, new JComponent[]{sourceCombo, targetCombo});
                if (JOptionPane.showConfirmDialog(this, form, "Semester Rollover", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION) {
                    int src = Integer.parseInt(sourceCombo.getSelectedItem().toString().split(" - ")[0]), tgt = Integer.parseInt(targetCombo.getSelectedItem().toString().split(" - ")[0]);
                    JOptionPane.showMessageDialog(this, "Successfully rolled over " + mgmtService.rolloverSemester(session, src, tgt) + " enrolments."); refreshAll();
                }
            } catch (Exception ex) { error(ex); }
        });
        
        actions.add(add); actions.add(close); actions.add(rollover);
        p.add(actions, BorderLayout.NORTH);
        p.add(tablePanel(() -> reportDAO.semesters(), new String[]{"Semester ID", "Year", "Term", "Status"}), BorderLayout.CENTER);
        return p;
    }

    private JPanel registrationPanel() {
        JPanel p = createBasePanel();
        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JComboBox<String> courseCombo = new JComboBox<>(), semesterCombo = new JComboBox<>();
        try {
            for (Object[] row : reportDAO.courses()) courseCombo.addItem(row[0] + " - " + row[1] + " (" + row[2] + ")");
            for (Object[] row : reportDAO.activeSemesters()) semesterCombo.addItem(row[0] + " - " + row[1]);
        } catch (Exception ex) { error(ex); }
        JButton register = new JButton("Register"), drop = new JButton("Drop Selected");
        form.add(new JLabel("Course:")); form.add(courseCombo); form.add(new JLabel("Semester:")); form.add(semesterCombo); form.add(register); form.add(drop);
        
        register.addActionListener(e -> {
            if (courseCombo.getSelectedItem() == null || semesterCombo.getSelectedItem() == null) return;
            try {
                mgmtService.registerStudent(session, Integer.parseInt(courseCombo.getSelectedItem().toString().split(" - ")[0]), Integer.parseInt(semesterCombo.getSelectedItem().toString().split(" - ")[0]));
                JOptionPane.showMessageDialog(this, "Registered successfully!"); refreshAll();
            } catch (Exception ex) { error(ex); }
        });

        drop.addActionListener(e -> {
            JTable table = getTableFromPanel(p);
            if (table == null || table.getSelectedRow() == -1) return;
            try { mgmtService.dropCourse(session, Integer.parseInt(table.getValueAt(table.getSelectedRow(), 0).toString())); JOptionPane.showMessageDialog(this, "Dropped."); refreshAll(); } catch (Exception ex) { error(ex); }
        });

        p.add(form, BorderLayout.NORTH);
        p.add(tablePanel(() -> reportDAO.report(session), new String[]{"Enrolment ID", "Course Code", "Course Name", "Year", "Term", "Status", "Grade"}), BorderLayout.CENTER);
        return p;
    }

    private JPanel gradePanel() {
        JPanel p = createBasePanel();
        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton gradeBtn = new JButton("Enter Grade for Selected Student");
        gradeBtn.addActionListener(e -> {
            JTable table = getTableFromPanel(p);
            if (table == null || table.getSelectedRow() == -1) { JOptionPane.showMessageDialog(this, "Select a student first."); return; }
            try {
                String gradeStr = JOptionPane.showInputDialog(this, "Enter grade (0-100) for " + table.getValueAt(table.getSelectedRow(), 2) + " " + table.getValueAt(table.getSelectedRow(), 3) + ":", "Grade Entry", JOptionPane.PLAIN_MESSAGE);
                if (gradeStr != null && !gradeStr.isEmpty()) { gradingService.recordGrade(Integer.parseInt(table.getValueAt(table.getSelectedRow(), 0).toString()), Double.parseDouble(gradeStr.trim()), session); refreshAll(); }
            } catch (Exception ex) { error(ex); }
        });
        form.add(gradeBtn);
        p.add(form, BorderLayout.NORTH);
        p.add(tablePanel(() -> reportDAO.report(session), new String[]{"Enrolment ID", "Student No.", "First Name", "Last Name", "Course", "Year", "Term", "Status", "Grade"}), BorderLayout.CENTER);
        return p;
    }

    private JPanel reportsPanel() {
        JPanel p = createBasePanel();
        String[] cols = session.roleName().equals("STUDENT") ? new String[]{"Enrolment ID", "Course Code", "Course", "Year", "Term", "Status", "Grade"} : new String[]{"Enrolment ID", "Student No.", "First Name", "Last Name", "Course", "Year", "Term", "Status", "Grade"};
        p.add(tablePanel(() -> reportDAO.report(session), cols), BorderLayout.CENTER);
        return p;
    }

    private JPanel createBasePanel() { JPanel p = new JPanel(new BorderLayout(10, 10)); p.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15)); return p; }

    private JPanel createForm(String[] labels, JComponent[] fields) {
        JPanel panel = new JPanel(new GridBagLayout()); GridBagConstraints gbc = new GridBagConstraints(); gbc.insets = new Insets(5, 5, 5, 5); gbc.fill = GridBagConstraints.HORIZONTAL;
        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0; gbc.gridy = i; panel.add(new JLabel(labels[i] + ":"), gbc);
            gbc.gridx = 1; gbc.gridy = i; fields[i].setPreferredSize(new Dimension(200, 30)); panel.add(fields[i], gbc);
        }
        return panel;
    }

    private JPanel tablePanel(DataSource source, String[] columns) {
        JPanel p = new JPanel(new BorderLayout());
        JTable table = new JTable();
        table.setAutoCreateRowSorter(true); table.setFillsViewportHeight(true);
        tableSources.put(table, source); tableColumns.put(table, columns);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField searchField = new JTextField(20);
        searchField.putClientProperty("JTextField.placeholderText", "Search records...");
        JButton exportBtn = new JButton("Export to CSV"), refresh = new JButton("Refresh");

        toolbar.add(new JLabel("Filter:")); toolbar.add(searchField); toolbar.add(refresh); toolbar.add(exportBtn);
        p.add(toolbar, BorderLayout.NORTH);

        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>();
        table.setRowSorter(sorter);
        tableSorters.put(table, sorter);
        searchField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filter(); } public void removeUpdate(javax.swing.event.DocumentEvent e) { filter(); } public void changedUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            private void filter() { if (searchField.getText().trim().isEmpty()) sorter.setRowFilter(null); else sorter.setRowFilter(RowFilter.regexFilter("(?i)" + searchField.getText())); }
        });

        exportBtn.addActionListener(e -> {
            JFileChooser fileChooser = new JFileChooser(); fileChooser.setDialogTitle("Save CSV");
            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try (java.io.PrintWriter pw = new java.io.PrintWriter(fileChooser.getSelectedFile() + ".csv")) {
                    for (int i = 0; i < table.getColumnCount(); i++) pw.print(table.getColumnName(i) + (i == table.getColumnCount() - 1 ? "" : ",")); pw.println();
                    for (int r = 0; r < table.getRowCount(); r++) { for (int c = 0; c < table.getColumnCount(); c++) pw.print((table.getValueAt(r, c) == null ? "" : table.getValueAt(r, c).toString().replace(",", " ")) + (c == table.getColumnCount() - 1 ? "" : ",")); pw.println(); }
                    JOptionPane.showMessageDialog(this, "Exported successfully!");
                } catch (Exception ex) { error(ex); }
            }
        });

        refresh.addActionListener(e -> { try { load(table, source, columns, sorter); } catch (Exception ex) { error(ex); } });
        p.add(new JScrollPane(table), BorderLayout.CENTER);
        try { load(table, source, columns, sorter); } catch (Exception ex) { error(ex); }
        return p;
    }

    private void refreshAll() {
        for (JTable table : tableSources.keySet()) {
            try { 
                load(table, tableSources.get(table), tableColumns.get(table), tableSorters.get(table)); 
            } catch (Exception ex) { 
                error(ex); 
            } 
        } 
        revalidate(); 
        repaint(); 
    }

    private void load(JTable table, DataSource source, String[] columns, TableRowSorter<DefaultTableModel> sorter) throws Exception {
        List<Object[]> rows = source.get();
        DefaultTableModel model = new DefaultTableModel(columns, 0) { public boolean isCellEditable(int r, int c) { return false; } };
        for (Object[] row : rows) model.addRow(row);
        table.setModel(model); sorter.setModel(model);
    }

    private void deleteAction(JPanel panel, String entityName, int idColumnIndex, DeleteOperation op) {
        JTable table = getTableFromPanel(panel);
        if (table == null || table.getSelectedRow() == -1) { JOptionPane.showMessageDialog(this, "Please select a " + entityName + " to delete."); return; }
        if (JOptionPane.showConfirmDialog(this, "Delete this " + entityName + "?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            try { op.delete(Integer.parseInt(table.getValueAt(table.getSelectedRow(), idColumnIndex).toString())); JOptionPane.showMessageDialog(this, "Deleted."); refreshAll(); } catch (Exception ex) { error(ex); }
        }
    }

    private JTable getTableFromPanel(JPanel panel) {
        for (Component comp : panel.getComponents()) {
            if (comp instanceof JScrollPane) return (JTable) ((JScrollPane) comp).getViewport().getView();
            else if (comp instanceof JPanel) { JTable table = getTableFromPanel((JPanel) comp); if (table != null) return table; }
        }
        return null;
    }

    private void error(Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "AAMS Error", JOptionPane.ERROR_MESSAGE); }

    @FunctionalInterface private interface DataSource { List<Object[]> get() throws Exception; }
    @FunctionalInterface private interface DeleteOperation { void delete(int id) throws Exception; }
}
