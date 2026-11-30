package com.spas.crss.ui;

import com.spas.crss.model.CoD;
import com.spas.crss.model.Course;
import com.spas.crss.model.Lecturer;
import com.spas.crss.model.Registration;
import com.spas.crss.model.Schedule;
import com.spas.crss.model.Student;
import com.spas.crss.model.Timetabler;
import com.spas.crss.service.DatabaseManager;
import com.spas.crss.service.ScheduleGenerator;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableModel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class DesktopUI {
    private static final String CURRENT_SEMESTER = "2026/2027 Sem 1";
    private static final Color NAVY = new Color(25, 42, 68);
    private static final Color ACCENT = new Color(31, 135, 117);
    private static final Color BACKGROUND = new Color(245, 247, 251);
    private static final Color MUTED = new Color(104, 116, 135);
    private static final Color WHITE = Color.WHITE;

    private final DatabaseManager db;
    private final ScheduleGenerator scheduleGenerator;
    private JFrame frame;
    private JPanel pageHost;
    private JLabel storageStatus;
    private Object currentUser;

    public DesktopUI() {
        this(new DatabaseManager());
    }

    public DesktopUI(DatabaseManager db) {
        this.db = db;
        this.scheduleGenerator = new ScheduleGenerator(db);
    }

    public void start() {
        frame = new JFrame("CRSS | Course Registration and Scheduling");
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                try {
                    db.close();
                } catch (DatabaseManager.DatabaseException exception) {
                    showMessage(exception.getMessage(), JOptionPane.ERROR_MESSAGE);
                } finally {
                    frame.dispose();
                }
            }
        });
        frame.setMinimumSize(new Dimension(1000, 680));
        frame.setSize(1220, 800);
        frame.setLocationRelativeTo(null);
        showLogin();
        frame.setVisible(true);
    }

    private void showLogin() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BACKGROUND);

        JPanel brand = new JPanel();
        brand.setBackground(NAVY);
        brand.setBorder(BorderFactory.createEmptyBorder(60, 42, 42, 42));
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        JLabel mark = new JLabel("CRSS");
        mark.setForeground(WHITE);
        mark.setFont(mark.getFont().deriveFont(Font.BOLD, 34f));
        JLabel brandTitle = new JLabel("<html>Course Registration<br>and Scheduling System</html>");
        brandTitle.setForeground(WHITE);
        brandTitle.setFont(brandTitle.getFont().deriveFont(Font.BOLD, 22f));
        brandTitle.setBorder(BorderFactory.createEmptyBorder(18, 0, 12, 0));
        JLabel brandText = new JLabel("<html>Manage courses, registrations and<br>weekly schedules in one place.</html>");
        brandText.setForeground(new Color(205, 216, 231));
        brandText.setFont(brandText.getFont().deriveFont(15f));
        brand.add(mark);
        brand.add(brandTitle);
        brand.add(brandText);
        brand.add(Box.createVerticalStrut(22));
        brand.add(createStudyIllustration());
        brand.add(Box.createVerticalGlue());
        JLabel semester = new JLabel("Academic year 2026/2027  |  Semester 1");
        semester.setForeground(new Color(205, 216, 231));
        brand.add(semester);
        root.add(brand, BorderLayout.WEST);
        brand.setPreferredSize(new Dimension(410, 600));

        JPanel formArea = new JPanel(new GridLayout(1, 1));
        formArea.setOpaque(false);
        formArea.setBorder(BorderFactory.createEmptyBorder(42, 55, 42, 55));
        JPanel form = new JPanel();
        form.setBackground(WHITE);
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 231, 239)),
                BorderFactory.createEmptyBorder(34, 38, 34, 38)));
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("Welcome back");
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 26f));
        JLabel subheading = new JLabel("Sign in to continue to your CRSS workspace.");
        subheading.setForeground(MUTED);
        subheading.setBorder(BorderFactory.createEmptyBorder(7, 0, 12, 0));

        JTextField idField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        styleInput(idField);
        styleInput(passwordField);
        form.add(heading);
        form.add(subheading);
        form.add(createStorageStatusLabel());
        form.add(Box.createVerticalStrut(18));
        form.add(fieldGroup("User ID", idField));
        form.add(Box.createVerticalStrut(14));
        form.add(fieldGroup("Password", passwordField));
        form.add(Box.createVerticalStrut(22));

        JButton loginButton = button("Sign in", ACCENT);
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        form.add(loginButton);
        form.add(Box.createVerticalStrut(22));

        JTextArea demoAccounts = new JTextArea(
                "DEMO ACCESS\n" +
                "Student     STU001 / stu123\n" +
                "Lecturer    LEC001 / lec123\n" +
                "Coordinator COD001 / cod123\n" +
                "Timetabler  TIM001 / tim123");
        demoAccounts.setEditable(false);
        demoAccounts.setFocusable(false);
        demoAccounts.setBackground(new Color(242, 246, 250));
        demoAccounts.setForeground(new Color(70, 83, 102));
        demoAccounts.setFont(demoAccounts.getFont().deriveFont(13f));
        demoAccounts.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        form.add(demoAccounts);
        formArea.add(form);
        root.add(formArea, BorderLayout.CENTER);

        ActionListener signIn = event -> {
            String id = idField.getText().trim().toUpperCase();
            String password = new String(passwordField.getPassword());
            if (id.isEmpty() || password.isEmpty()) {
                showMessage("Enter both your user ID and password.", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Object user = db.login(id, password);
            if (user == null) {
                showMessage("The ID or password is not correct. Please try again.", JOptionPane.ERROR_MESSAGE);
                passwordField.setText("");
                passwordField.requestFocusInWindow();
                return;
            }
            currentUser = user;
            showDashboard();
        };
        loginButton.addActionListener(signIn);
        passwordField.addActionListener(signIn);
        idField.addActionListener(event -> passwordField.requestFocusInWindow());
        frame.setContentPane(root);
        frame.getRootPane().setDefaultButton(loginButton);
    }

    private JPanel fieldGroup(String label, JComponent field) {
        JPanel group = new JPanel(new BorderLayout(0, 7));
        group.setOpaque(false);
        group.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel caption = new JLabel(label);
        caption.setFont(caption.getFont().deriveFont(Font.BOLD, 13f));
        group.add(caption, BorderLayout.NORTH);
        group.add(field, BorderLayout.CENTER);
        group.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));
        return group;
    }

    private void showDashboard() {
        JPanel shell = new JPanel(new BorderLayout());
        shell.setBackground(BACKGROUND);
        shell.add(createSidebar(), BorderLayout.WEST);

        JPanel workspace = new JPanel(new BorderLayout());
        workspace.setBackground(BACKGROUND);
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(226, 231, 239)),
                BorderFactory.createEmptyBorder(16, 26, 16, 26)));
        JLabel appName = new JLabel("CRSS  /  " + roleLabel());
        appName.setForeground(NAVY);
        appName.setFont(appName.getFont().deriveFont(Font.BOLD, 15f));
        storageStatus = createStorageStatusLabel();
        JLabel account = new JLabel(userName() + "  ·  " + userId());
        account.setForeground(MUTED);
        topBar.add(appName, BorderLayout.WEST);
        topBar.add(storageStatus, BorderLayout.CENTER);
        topBar.add(account, BorderLayout.EAST);
        workspace.add(topBar, BorderLayout.NORTH);

        pageHost = new JPanel(new BorderLayout());
        pageHost.setBackground(BACKGROUND);
        workspace.add(pageHost, BorderLayout.CENTER);
        shell.add(workspace, BorderLayout.CENTER);
        frame.setContentPane(shell);
        showPage("Overview");
        frame.revalidate();
        frame.repaint();
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(NAVY);
        sidebar.setPreferredSize(new Dimension(230, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 14, 16, 14));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel logo = new JLabel("CRSS");
        logo.setForeground(WHITE);
        logo.setFont(logo.getFont().deriveFont(Font.BOLD, 25f));
        JLabel semester = new JLabel("2026/2027 · Semester 1");
        semester.setForeground(new Color(184, 199, 219));
        semester.setFont(semester.getFont().deriveFont(11f));
        top.add(logo);
        top.add(Box.createVerticalStrut(4));
        top.add(semester);
        top.add(Box.createVerticalStrut(28));

        JPanel navigation = new JPanel();
        navigation.setOpaque(false);
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        for (String page : navigationItems()) {
            JButton navButton = new JButton(page);
            navButton.setHorizontalAlignment(SwingConstants.LEFT);
            navButton.setForeground(new Color(235, 240, 247));
            navButton.setBackground(NAVY);
            navButton.setFont(navButton.getFont().deriveFont(14f));
            navButton.setFocusPainted(false);
            navButton.setBorder(BorderFactory.createEmptyBorder(12, 13, 12, 8));
            navButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            navButton.addActionListener(event -> showPage(page));
            navigation.add(navButton);
        }
        top.add(navigation);
        sidebar.add(top, BorderLayout.NORTH);

        JButton logout = new JButton("Sign out");
        logout.setForeground(WHITE);
        logout.setBackground(new Color(53, 69, 92));
        logout.setFocusPainted(false);
        logout.setBorder(BorderFactory.createEmptyBorder(11, 12, 11, 12));
        logout.addActionListener(event -> {
            currentUser = null;
            showLogin();
            frame.revalidate();
            frame.repaint();
        });
        sidebar.add(logout, BorderLayout.SOUTH);
        return sidebar;
    }

    private List<String> navigationItems() {
        if (currentUser instanceof Student) {
            return List.of("Overview", "Browse courses", "My courses", "My timetable",
                    "Department timetable", "Change password");
        }
        if (currentUser instanceof Lecturer) {
            return List.of("Overview", "Assigned courses", "Teaching timetable",
                    "Department timetable", "Change password");
        }
        if (currentUser instanceof Timetabler) {
            return List.of("Overview", "Manage timetable", "Department timetable", "Change password");
        }
        if (currentUser instanceof CoD) {
            return List.of("Overview", "Course catalogue", "Department timetable", "Accounts",
                    "Enrolments", "Credit limits", "Conflict report");
        }
        return List.of();
    }

    private void showPage(String page) {
        refreshStorageStatus();
        if (pageHost == null) {
            return;
        }
        if (List.of("My timetable", "Teaching timetable", "Department timetable", "Manage timetable")
                .contains(page)) {
            refreshSharedTimetable();
        }
        JPanel content;
        if (currentUser instanceof Student student) {
            content = switch (page) {
                case "Browse courses" -> studentBrowsePage(student);
                case "My courses" -> studentCoursesPage(student);
                case "My timetable" -> timetablePage("My timetable", "Your confirmed courses for the semester.",
                        student.getRegisteredCourses());
                case "Department timetable" -> departmentTimetablePage();
                case "Change password" -> changePasswordPage();
                default -> studentOverview(student);
            };
        } else if (currentUser instanceof Lecturer lecturer) {
            content = switch (page) {
                case "Assigned courses" -> lecturerCoursesPage(lecturer);
                case "Teaching timetable" -> timetablePage("Teaching timetable",
                        "Scheduled classes assigned to you.", lecturer.viewAssignedCourses());
                case "Department timetable" -> departmentTimetablePage();
                case "Change password" -> changePasswordPage();
                default -> lecturerOverview(lecturer);
            };
        } else if (currentUser instanceof Timetabler) {
            content = switch (page) {
                case "Manage timetable" -> manageTimetablePage();
                case "Department timetable" -> departmentTimetablePage();
                case "Change password" -> changePasswordPage();
                default -> timetablerOverview();
            };
        } else if (currentUser instanceof CoD) {
            content = switch (page) {
                case "Course catalogue" -> codCoursesPage();
                case "Department timetable" -> departmentTimetablePage();
                case "Accounts" -> accountsPage();
                case "Enrolments" -> enrolmentsPage();
                case "Credit limits" -> creditLimitsPage();
                case "Conflict report" -> conflictReportPage();
                default -> codOverview();
            };
        } else {
            showLogin();
            return;
        }
        pageHost.removeAll();
        pageHost.add(content, BorderLayout.CENTER);
        pageHost.revalidate();
        pageHost.repaint();
    }

    private JLabel createStorageStatusLabel() {
        storageStatus = new JLabel();
        storageStatus.setFont(storageStatus.getFont().deriveFont(Font.BOLD, 12f));
        storageStatus.setAlignmentX(Component.LEFT_ALIGNMENT);
        refreshStorageStatus();
        return storageStatus;
    }

    private void refreshStorageStatus() {
        if (storageStatus == null) {
            return;
        }
        if (db.isDatabaseConnected()) {
            storageStatus.setText("MySQL mode · changes save when connected");
            storageStatus.setForeground(ACCENT);
            storageStatus.setToolTipText(
                    "CRSS saves changes to MySQL while connected and continues with local data if the connection is lost.");
        } else {
            storageStatus.setText("Local session");
            storageStatus.setForeground(new Color(164, 105, 28));
            storageStatus.setToolTipText(db.getOfflineReason()
                    + " CRSS is running without a MySQL connection.");
        }
    }

    private JLabel createStudyIllustration() {
        BufferedImage illustration = new BufferedImage(320, 176, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = illustration.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setPaint(new GradientPaint(0, 0, new Color(51, 83, 117, 230),
                320, 176, new Color(31, 135, 117, 180)));
        graphics.fill(new RoundRectangle2D.Float(1, 1, 318, 174, 24, 24));
        graphics.setColor(new Color(114, 211, 192, 100));
        graphics.fill(new Ellipse2D.Float(203, -42, 150, 150));
        graphics.setColor(new Color(106, 151, 201, 95));
        graphics.fill(new Ellipse2D.Float(-46, 118, 142, 100));

        graphics.setColor(new Color(14, 25, 43, 70));
        graphics.fill(new RoundRectangle2D.Float(47, 42, 148, 105, 14, 14));
        graphics.setColor(WHITE);
        graphics.fill(new RoundRectangle2D.Float(41, 34, 148, 105, 14, 14));
        graphics.setColor(new Color(239, 243, 248));
        graphics.fill(new RoundRectangle2D.Float(54, 46, 122, 17, 7, 7));
        graphics.setColor(ACCENT);
        graphics.fill(new Ellipse2D.Float(58, 72, 9, 9));
        graphics.fill(new Ellipse2D.Float(58, 94, 9, 9));
        graphics.fill(new Ellipse2D.Float(58, 116, 9, 9));
        graphics.setColor(new Color(203, 213, 227));
        graphics.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.drawLine(76, 77, 165, 77);
        graphics.drawLine(76, 99, 155, 99);
        graphics.drawLine(76, 121, 160, 121);

        graphics.setColor(new Color(249, 196, 91));
        Path2D cap = new Path2D.Float();
        cap.moveTo(214, 57);
        cap.lineTo(254, 40);
        cap.lineTo(295, 57);
        cap.lineTo(254, 74);
        cap.closePath();
        graphics.fill(cap);
        graphics.setColor(new Color(255, 226, 164));
        graphics.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        graphics.drawLine(254, 74, 254, 86);
        graphics.drawLine(295, 57, 295, 76);
        graphics.fill(new Ellipse2D.Float(251, 83, 7, 7));
        graphics.fill(new Ellipse2D.Float(292, 74, 6, 6));

        graphics.setColor(new Color(248, 250, 255));
        graphics.fill(new RoundRectangle2D.Float(206, 101, 83, 14, 6, 6));
        graphics.setColor(new Color(249, 196, 91));
        graphics.fill(new RoundRectangle2D.Float(197, 118, 88, 14, 6, 6));
        graphics.setColor(new Color(141, 174, 224));
        graphics.fill(new RoundRectangle2D.Float(210, 135, 78, 14, 6, 6));
        graphics.dispose();

        JLabel image = new JLabel(new ImageIcon(illustration));
        image.setAlignmentX(Component.LEFT_ALIGNMENT);
        image.setToolTipText("Study planner, books and graduation cap illustration");
        image.getAccessibleContext().setAccessibleName("Study planner, books and graduation cap illustration");
        return image;
    }

    private JPanel studentOverview(Student student) {
        JPanel body = new JPanel(new BorderLayout(0, 20));
        body.setOpaque(false);
        JPanel cards = new JPanel(new GridLayout(1, 3, 14, 0));
        cards.setOpaque(false);
        cards.add(statCard("Registered credits", student.getCurrentCredits() + " / " + student.getMaxCredits(),
                "Minimum load: " + student.getMinCredits() + " credits"));
        cards.add(statCard("My courses", String.valueOf(student.getRegisteredCourses().size()),
                "Confirmed registrations"));
        cards.add(statCard("Available courses", String.valueOf(db.getCoursesForSemester(CURRENT_SEMESTER).size()),
                "For " + CURRENT_SEMESTER));
        body.add(cards, BorderLayout.NORTH);

        JPanel welcome = new JPanel(new BorderLayout(0, 12));
        welcome.setBackground(WHITE);
        welcome.setBorder(cardBorder());
        JLabel title = new JLabel("Welcome, " + student.getName());
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        JLabel description = new JLabel("<html>Browse this semester's courses, check prerequisites and available seats, "
                + "then select courses to register.</html>");
        description.setForeground(MUTED);
        JButton browse = button("Browse available courses", ACCENT);
        browse.addActionListener(event -> showPage("Browse courses"));
        welcome.add(title, BorderLayout.NORTH);
        welcome.add(description, BorderLayout.CENTER);
        welcome.add(browse, BorderLayout.EAST);
        body.add(welcome, BorderLayout.CENTER);
        return page("Student overview", "Registration and credit-load summary.", body);
    }

    private JPanel studentBrowsePage(Student student) {
        JTable table = createTable("Code", "Course", "Credits", "Seats left", "Lecturer", "Schedule", "Prerequisites");
        DefaultTableModel model = model(table);
        for (Course course : sortedCourses(db.getCoursesForSemester(CURRENT_SEMESTER))) {
            Schedule schedule = course.getSchedule();
            model.addRow(new Object[]{
                    course.getCourseCode(), course.getTitle(), course.getCreditHours(),
                    course.getRemainingSeats(), course.getLecturer() == null ? "Unassigned" : course.getLecturer().getName(),
                    schedule == null ? "Not scheduled" : schedule.getTimeSlot() + " · " + schedule.getRoom(),
                    String.join(", ", course.getPrerequisites())
            });
        }

        JButton register = button("Register selected courses", ACCENT);
        register.addActionListener(event -> {
            List<String> codes = selectedCodes(table);
            if (codes.isEmpty()) {
                showMessage("Select one or more courses in the table first.", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                showResult(db.registerStudentForCourses(student, codes, CURRENT_SEMESTER));
                showPage("Browse courses");
            } catch (DatabaseManager.DatabaseException exception) {
                showDatabaseFailure(exception);
            }
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(register);
        JPanel body = tableBody("Select one or more courses. Registration checks prerequisites, clashes, capacity and credit limits.",
                table, actions);
        return page("Browse courses", "Course offerings for " + CURRENT_SEMESTER + ".", body);
    }

    private JPanel studentCoursesPage(Student student) {
        JTable table = createTable("Code", "Course", "Credits", "Schedule", "Room");
        DefaultTableModel model = model(table);
        for (Course course : sortedCourses(student.getRegisteredCourses())) {
            Schedule schedule = course.getSchedule();
            model.addRow(new Object[]{
                    course.getCourseCode(), course.getTitle(), course.getCreditHours(),
                    schedule == null ? "Not scheduled" : schedule.getTimeSlot(),
                    schedule == null ? "—" : schedule.getRoom()
            });
        }
        JButton drop = button("Drop selected course", new Color(174, 64, 69));
        drop.addActionListener(event -> {
            String code = selectedCode(table);
            if (code == null) {
                showMessage("Select a registered course to drop.", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (confirm("Drop " + code + " from your registered courses?")) {
                try {
                    showResult(db.dropCourse(student, code));
                    showPage("My courses");
                } catch (DatabaseManager.DatabaseException exception) {
                    showDatabaseFailure(exception);
                }
            }
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(drop);
        JPanel body = tableBody("Current credits: " + student.getCurrentCredits() + " · Credit range: "
                + student.getMinCredits() + "–" + student.getMaxCredits(), table, actions);
        return page("My courses", "Your confirmed course registrations.", body);
    }

    private JPanel timetablePage(String title, String subtitle, List<Course> courses) {
        JTable table = createTable("Day", "Time", "Code", "Course", "Room");
        DefaultTableModel model = model(table);
        List<Course> sorted = sortedCourses(courses);
        sorted.sort(Comparator.comparingInt((Course course) -> course.getSchedule() == null
                        ? 7 : dayOrder(course.getSchedule().getDay()))
                .thenComparing(course -> course.getSchedule() == null
                        ? "99:99" : course.getSchedule().getStartTime()));
        for (Course course : sorted) {
            Schedule schedule = course.getSchedule();
            model.addRow(new Object[]{
                    schedule == null ? "Not scheduled" : schedule.getDay(),
                    schedule == null ? "—" : schedule.getStartTime() + "–" + schedule.getEndTime(),
                    course.getCourseCode(), course.getTitle(),
                    schedule == null ? "—" : schedule.getRoom()
            });
        }
        JPanel body = tableBody("Classes are ordered by day and start time.", table, null);
        return page(title, subtitle, body);
    }

    private JPanel departmentTimetablePage() {
        JTable table = createTable("Code", "Course", "Lecturer", "Day", "Time", "Room");
        fillTimetableTable(table, timetableCourses());
        JButton refresh = button("Refresh timetable", ACCENT);
        refresh.addActionListener(event -> showPage("Department timetable"));
        JPanel actions = actionBar(refresh);
        return page("Department timetable", "Published course schedules for " + CURRENT_SEMESTER + ".",
                tableBody("Schedules are published by the appointed Timetabler.", table, actions));
    }

    private JPanel manageTimetablePage() {
        Timetabler timetabler = (Timetabler) currentUser;
        boolean appointed = false;
        try {
            appointed = db.isAppointedTimetabler(timetabler);
        } catch (DatabaseManager.DatabaseException exception) {
            showDatabaseFailure(exception);
        }
        JTable table = createTable("Code", "Course", "Lecturer", "Day", "Time", "Room");
        fillTimetableTable(table, timetableCourses());
        JButton edit = button("Create / edit selected", ACCENT);
        JButton generate = button("Generate unscheduled", new Color(62, 99, 153));
        edit.setEnabled(appointed);
        generate.setEnabled(appointed);
        edit.addActionListener(event -> editCourseSchedule(table));
        generate.addActionListener(event -> {
            try {
                showResult(scheduleGenerator.generate(timetabler, CURRENT_SEMESTER));
                showPage("Manage timetable");
            } catch (SecurityException exception) {
                showMessage(exception.getMessage(), JOptionPane.WARNING_MESSAGE);
            } catch (DatabaseManager.DatabaseException exception) {
                showDatabaseFailure(exception);
            }
        });
        JPanel actions = actionBar(edit, generate);
        String description = appointed
                ? "Select a course to create or edit its published timetable entry."
                : "Only the Timetabler appointed by the CoD can edit this shared timetable.";
        String subtitle = appointed
                ? "You are appointed to manage the shared schedule for " + CURRENT_SEMESTER + "."
                : "The CoD has appointed another Timetabler to manage this schedule.";
        return page("Manage timetable", subtitle, tableBody(description, table, actions));
    }

    private void refreshSharedTimetable() {
        try {
            db.refreshSchedules();
        } catch (DatabaseManager.DatabaseException exception) {
            showDatabaseFailure(exception);
        }
    }

    private JPanel timetablerOverview() {
        JPanel body = new JPanel(new BorderLayout(0, 20));
        body.setOpaque(false);
        JPanel cards = new JPanel(new GridLayout(1, 2, 14, 0));
        cards.setOpaque(false);
        long scheduled = db.getCoursesForSemester(CURRENT_SEMESTER).stream()
                .filter(course -> course.getSchedule() != null).count();
        long unscheduled = db.getCoursesForSemester(CURRENT_SEMESTER).size() - scheduled;
        cards.add(statCard("Scheduled courses", String.valueOf(scheduled), "Published for this semester"));
        cards.add(statCard("Need scheduling", String.valueOf(unscheduled), "Available to add to the timetable"));
        body.add(cards, BorderLayout.NORTH);
        JLabel description = new JLabel("Create and publish the department timetable for " + CURRENT_SEMESTER + ".");
        description.setForeground(MUTED);
        JPanel welcome = new JPanel(new BorderLayout());
        welcome.setBackground(WHITE);
        welcome.setBorder(cardBorder());
        welcome.add(description, BorderLayout.CENTER);
        body.add(welcome, BorderLayout.CENTER);
        return page("Timetabler workspace", "Manage schedules for all courses.", body);
    }

    private List<Course> timetableCourses() {
        List<Course> sorted = sortedCourses(db.getCoursesForSemester(CURRENT_SEMESTER));
        sorted.sort(Comparator.comparingInt((Course course) -> course.getSchedule() == null
                        ? 7 : dayOrder(course.getSchedule().getDay()))
                .thenComparing(course -> course.getSchedule() == null
                        ? "99:99" : course.getSchedule().getStartTime())
                .thenComparing(Course::getCourseCode));
        return sorted;
    }

    private void fillTimetableTable(JTable table, Collection<Course> courses) {
        DefaultTableModel model = model(table);
        for (Course course : courses) {
            Schedule schedule = course.getSchedule();
            model.addRow(new Object[]{
                    course.getCourseCode(),
                    course.getTitle(),
                    course.getLecturer() == null ? "Unassigned" : course.getLecturer().getName(),
                    schedule == null ? "Not scheduled" : schedule.getDay(),
                    schedule == null ? "—" : schedule.getStartTime() + "–" + schedule.getEndTime(),
                    schedule == null ? "—" : schedule.getRoom()
            });
        }
    }

    private void editCourseSchedule(JTable table) {
        String selectedCode = selectedCode(table);
        if (selectedCode == null) {
            showMessage("Select a course before creating or editing its schedule.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        List<Course> courses = sortedCourses(db.getCoursesForSemester(CURRENT_SEMESTER));
        JComboBox<Course> courseField = new JComboBox<>(courses.toArray(new Course[0]));
        courseField.setSelectedItem(db.getCourse(selectedCode));
        JComboBox<String> dayField = new JComboBox<>(db.getDays().toArray(new String[0]));
        List<String[]> slots = new ArrayList<>(db.getTimeSlots());
        for (Course course : courses) {
            Schedule schedule = course.getSchedule();
            if (schedule != null && slots.stream().noneMatch(slot ->
                    slot[0].equals(schedule.getStartTime()) && slot[1].equals(schedule.getEndTime()))) {
                slots.add(new String[]{schedule.getStartTime(), schedule.getEndTime()});
            }
        }
        String[] slotLabels = slots.stream()
                .map(slot -> slot[0] + "–" + slot[1])
                .toArray(String[]::new);
        JComboBox<String> timeField = new JComboBox<>(slotLabels);
        JComboBox<String> roomField = new JComboBox<>(db.getRooms().toArray(new String[0]));
        ActionListener updateFields = event -> {
            Course course = (Course) courseField.getSelectedItem();
            Schedule schedule = course == null ? null : course.getSchedule();
            if (schedule == null) {
                dayField.setSelectedIndex(0);
                timeField.setSelectedIndex(0);
                roomField.setSelectedIndex(0);
                return;
            }
            dayField.setSelectedItem(schedule.getDay());
            timeField.setSelectedItem(schedule.getStartTime() + "–" + schedule.getEndTime());
            roomField.setSelectedItem(schedule.getRoom());
        };
        updateFields.actionPerformed(null);
        courseField.addActionListener(updateFields);
        JPanel form = formPanel("Course", courseField, "Day", dayField,
                "Time", timeField, "Room", roomField);
        if (JOptionPane.showConfirmDialog(frame, form, "Create or edit timetable entry",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        Course course = (Course) courseField.getSelectedItem();
        if (course == null) {
            showMessage("Select a course before saving its schedule.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String[] slot = slots.get(timeField.getSelectedIndex());
        Schedule previous = course.getSchedule();
        Schedule schedule = new Schedule(previous == null ? db.nextScheduleId() : previous.getScheduleId(),
                (String) dayField.getSelectedItem(), slot[0], slot[1], (String) roomField.getSelectedItem());
        schedule.setCourse(course);
        try {
            db.saveSchedule((Timetabler) currentUser, schedule);
            showMessage("Timetable entry saved and published for " + course.getCourseCode() + ".",
                    JOptionPane.INFORMATION_MESSAGE);
            showPage("Manage timetable");
        } catch (SecurityException exception) {
            showMessage(exception.getMessage(), JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException exception) {
            showMessage(exception.getMessage(), JOptionPane.WARNING_MESSAGE);
        } catch (DatabaseManager.DatabaseException exception) {
            showDatabaseFailure(exception);
        }
    }

    private JPanel lecturerOverview(Lecturer lecturer) {
        JPanel body = new JPanel(new BorderLayout(0, 20));
        body.setOpaque(false);
        JPanel cards = new JPanel(new GridLayout(1, 2, 14, 0));
        cards.setOpaque(false);
        cards.add(statCard("Assigned courses", String.valueOf(lecturer.getAssignedCourses().size()),
                "This semester"));
        cards.add(statCard("Assignment status", lecturer.isConfirmedAssignment() ? "Confirmed" : "Awaiting confirmation",
                "Confirm to acknowledge your teaching assignment"));
        body.add(cards, BorderLayout.NORTH);

        JPanel welcome = new JPanel(new BorderLayout(0, 12));
        welcome.setBackground(WHITE);
        welcome.setBorder(cardBorder());
        JLabel title = new JLabel("Welcome, " + lecturer.getName());
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        JLabel description = new JLabel("View assigned courses, student lists and your weekly teaching timetable.");
        description.setForeground(MUTED);
        JButton confirmButton = button(
                lecturer.isConfirmedAssignment() ? "Assignment confirmed" : "Confirm assignment", ACCENT);
        confirmButton.setEnabled(!lecturer.isConfirmedAssignment());
        confirmButton.addActionListener(event -> {
            try {
                db.confirmLecturerAssignment(lecturer);
                showMessage("Your teaching assignment has been confirmed.", JOptionPane.INFORMATION_MESSAGE);
            } catch (DatabaseManager.DatabaseException exception) {
                showMessage(exception.getMessage(), JOptionPane.ERROR_MESSAGE);
            }
            showPage("Overview");
        });
        welcome.add(title, BorderLayout.NORTH);
        welcome.add(description, BorderLayout.CENTER);
        welcome.add(confirmButton, BorderLayout.EAST);
        body.add(welcome, BorderLayout.CENTER);
        return page("Lecturer overview", "Teaching assignment and timetable at a glance.", body);
    }

    private JPanel lecturerCoursesPage(Lecturer lecturer) {
        JTable table = createTable("Code", "Course", "Credits", "Schedule", "Room");
        DefaultTableModel model = model(table);
        for (Course course : sortedCourses(lecturer.viewAssignedCourses())) {
            Schedule schedule = course.getSchedule();
            model.addRow(new Object[]{
                    course.getCourseCode(), course.getTitle(), course.getCreditHours(),
                    schedule == null ? "Not scheduled" : schedule.getTimeSlot(),
                    schedule == null ? "—" : schedule.getRoom()
            });
        }
        JButton students = button("View registered students", ACCENT);
        students.addActionListener(event -> {
            String code = selectedCode(table);
            if (code == null) {
                showMessage("Select a course to view its students.", JOptionPane.WARNING_MESSAGE);
                return;
            }
            showStudentsForCourse(code);
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(students);
        return page("Assigned courses", "Courses currently assigned to you.",
                tableBody("Select a course to see the confirmed student list.", table, actions));
    }

    private void showStudentsForCourse(String courseCode) {
        JTable table = createTable("Student ID", "Name", "Email");
        DefaultTableModel model = model(table);
        db.getStudentsForCourse(courseCode).stream()
                .sorted(Comparator.comparing(Student::getStudentId))
                .forEach(student -> model.addRow(new Object[]{
                        student.getStudentId(), student.getName(), student.getEmail()
                }));
        JOptionPane.showMessageDialog(frame, new JScrollPane(table),
                "Students registered for " + courseCode, JOptionPane.INFORMATION_MESSAGE);
    }

    private JPanel codOverview() {
        JPanel body = new JPanel(new BorderLayout(0, 20));
        body.setOpaque(false);
        List<Course> courses = db.getAllCourses();
        long unassigned = courses.stream().filter(course -> course.getLecturer() == null).count();
        long unscheduled = courses.stream().filter(course -> course.getSchedule() == null).count();
        JPanel cards = new JPanel(new GridLayout(1, 3, 14, 0));
        cards.setOpaque(false);
        cards.add(statCard("Courses", String.valueOf(courses.size()), "In the catalogue"));
        cards.add(statCard("Need lecturer", String.valueOf(unassigned), "Assignments to review"));
        cards.add(statCard("Need schedule", String.valueOf(unscheduled), "For this semester"));
        body.add(cards, BorderLayout.NORTH);

        JPanel welcome = new JPanel(new BorderLayout(0, 12));
        welcome.setBackground(WHITE);
        welcome.setBorder(cardBorder());
        JLabel title = new JLabel("Coordinator workspace");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        JLabel description = new JLabel("<html>Manage course offerings, lecturer assignments, enrolments and student credit limits.<br>"
                + "The Timetabler creates and publishes the shared timetable.</html>");
        description.setForeground(MUTED);
        welcome.add(title, BorderLayout.NORTH);
        welcome.add(description, BorderLayout.CENTER);
        body.add(welcome, BorderLayout.CENTER);
        return page("Coordinator overview", "Department course and enrolment management.", body);
    }

    private JPanel codCoursesPage() {
        JTable table = createTable("Code", "Course", "Credits", "Seats", "Lecturer", "Schedule", "Prerequisites");
        fillCourseTable(table, db.getAllCourses());
        JButton add = button("Add course", ACCENT);
        JButton edit = button("Edit selected", new Color(62, 99, 153));
        JButton assign = button("Assign lecturer", new Color(62, 99, 153));
        add.addActionListener(event -> addCourse());
        edit.addActionListener(event -> editCourse(table));
        assign.addActionListener(event -> assignLecturer(table));
        JPanel actions = actionBar(add, edit, assign);
        return page("Course catalogue", "Review course details and manage teaching assignments.",
                tableBody("Select a course before editing or assigning a lecturer.", table, actions));
    }

    private void addCourse() {
        JTextField code = new JTextField();
        JTextField title = new JTextField();
        JTextField credits = new JTextField("3");
        JTextField capacity = new JTextField("30");
        JTextField prerequisites = new JTextField();
        JPanel form = formPanel(
                "Course code", code,
                "Course title", title,
                "Credit hours", credits,
                "Capacity", capacity,
                "Prerequisites (comma-separated)", prerequisites);
        if (JOptionPane.showConfirmDialog(frame, form, "Add course", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        String normalizedCode = code.getText().trim().toUpperCase();
        String normalizedTitle = title.getText().trim();
        if (normalizedCode.isEmpty() || normalizedTitle.isEmpty()) {
            showMessage("Course code and title are required.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (db.getCourse(normalizedCode) != null) {
            showMessage("A course with that code already exists.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Integer creditValue = positiveInteger(credits.getText(), "Credit hours");
        Integer capacityValue = positiveInteger(capacity.getText(), "Capacity");
        if (creditValue == null || capacityValue == null) {
            return;
        }
        Course course = new Course(normalizedCode, normalizedTitle, creditValue, capacityValue, CURRENT_SEMESTER);
        for (String prerequisite : prerequisites.getText().split(",")) {
            String value = prerequisite.trim().toUpperCase();
            if (!value.isEmpty()) {
                course.addPrerequisite(value);
            }
        }
        try {
            db.addCourse(course);
            showMessage("Course " + normalizedCode + " was added.", JOptionPane.INFORMATION_MESSAGE);
            showPage("Course catalogue");
        } catch (DatabaseManager.DatabaseException exception) {
            showDatabaseFailure(exception);
        }
    }

    private void editCourse(JTable table) {
        Course course = selectedCourse(table);
        if (course == null) {
            showMessage("Select a course to edit.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JTextField title = new JTextField(course.getTitle());
        JTextField credits = new JTextField(String.valueOf(course.getCreditHours()));
        JTextField capacity = new JTextField(String.valueOf(course.getCapacity()));
        JPanel form = formPanel("Course code", new JLabel(course.getCourseCode()),
                "Course title", title, "Credit hours", credits, "Capacity", capacity);
        if (JOptionPane.showConfirmDialog(frame, form, "Edit course",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        Integer creditValue = optionalPositiveInteger(credits.getText());
        Integer capacityValue = optionalPositiveInteger(capacity.getText());
        if ((!credits.getText().isBlank() && creditValue == null)
                || (!capacity.getText().isBlank() && capacityValue == null)) {
            showMessage("Credit hours and capacity must be positive whole numbers.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            db.editCourse(course.getCourseCode(), title.getText().trim(), creditValue, capacityValue);
            showMessage("Course details were updated.", JOptionPane.INFORMATION_MESSAGE);
            showPage("Course catalogue");
        } catch (DatabaseManager.DatabaseException exception) {
            showDatabaseFailure(exception);
        }
    }

    private void assignLecturer(JTable table) {
        Course course = selectedCourse(table);
        if (course == null) {
            showMessage("Select a course before assigning a lecturer.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JComboBox<Lecturer> lecturers = new JComboBox<>(sortedLecturers(db.getAllLecturers())
                .toArray(new Lecturer[0]));
        JPanel form = formPanel("Course", new JLabel(course.getCourseCode() + " · " + course.getTitle()),
                "Lecturer", lecturers);
        if (JOptionPane.showConfirmDialog(frame, form, "Assign lecturer",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        Lecturer selected = (Lecturer) lecturers.getSelectedItem();
        if (selected == null) {
            showMessage("There are no lecturers available to assign.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            showResult(db.assignLecturer(course.getCourseCode(), selected.getLecturerId()));
            showPage("Course catalogue");
        } catch (DatabaseManager.DatabaseException exception) {
            showDatabaseFailure(exception);
        }
    }

    private JPanel enrolmentsPage() {
        JTable table = createTable("Registration ID", "Student", "Course", "Credits", "Semester");
        fillEnrolmentsTable(table);
        JButton approve = button("Approve", ACCENT);
        JButton reject = button("Reject", new Color(174, 64, 69));
        approve.addActionListener(event -> processEnrolment(table, true));
        reject.addActionListener(event -> processEnrolment(table, false));
        JPanel actions = actionBar(approve, reject);
        return page("Pending enrolments", "Review and approve or reject pending student registrations.",
                tableBody("Only pending requests are shown.", table, actions));
    }

    private void fillEnrolmentsTable(JTable table) {
        DefaultTableModel model = model(table);
        List<Registration> registrations = new ArrayList<>(db.getPendingRegistrations());
        registrations.sort(Comparator.comparing(Registration::getRegistrationId));
        for (Registration registration : registrations) {
            model.addRow(new Object[]{
                    registration.getRegistrationId(), registration.getStudent().getName(),
                    registration.getCourse().getCourseCode(), registration.getCourse().getCreditHours(),
                    registration.getSemester()
            });
        }
    }

    private void processEnrolment(JTable table, boolean approve) {
        String registrationId = selectedCode(table);
        if (registrationId == null) {
            showMessage("Select a pending registration first.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (confirm((approve ? "Approve " : "Reject ") + registrationId + "?")) {
            try {
                showResult(db.manageEnrolment(registrationId, approve));
                showPage("Enrolments");
            } catch (DatabaseManager.DatabaseException exception) {
                showDatabaseFailure(exception);
            }
        }
    }

    private JPanel creditLimitsPage() {
        JButton edit = button("Set credit limits", ACCENT);
        edit.addActionListener(event -> setCreditLimits());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(edit);
        JTable table = createTable("Student ID", "Student", "Current credits", "Minimum", "Maximum");
        fillCreditTable(table);
        return page("Student credit limits", "Review student loads and adjust min/max credit rules.",
                tableBody("Maximum credits cannot be set below the student's current registered load.",
                        table, actions));
    }

    private JPanel accountsPage() {
        JTable table = createTable("Role", "ID", "Name", "Email", "Password status", "Appointment");
        DefaultTableModel model = model(table);
        for (Student student : sortedStudents(db.getAllStudents())) {
            model.addRow(new Object[]{
                    "Student", student.getStudentId(), student.getName(), student.getEmail(),
                    student.isPasswordChanged() ? "Changed by user" : "Initial password", "—"
            });
        }
        for (Lecturer lecturer : sortedLecturers(db.getAllLecturers())) {
            model.addRow(new Object[]{
                    "Lecturer", lecturer.getLecturerId(), lecturer.getName(), lecturer.getEmail(),
                    lecturer.isPasswordChanged() ? "Changed by user" : "Initial password", "—"
            });
        }
        Timetabler appointedTimetabler;
        try {
            appointedTimetabler = db.getAppointedTimetabler();
        } catch (DatabaseManager.DatabaseException exception) {
            showDatabaseFailure(exception);
            appointedTimetabler = null;
        }
        for (Timetabler timetabler : db.getAllTimetablers()) {
            model.addRow(new Object[]{
                    "Timetabler", timetabler.getTimetablerId(), timetabler.getName(), timetabler.getEmail(),
                    timetabler.isPasswordChanged() ? "Changed by user" : "Initial password",
                    timetabler == appointedTimetabler ? "Appointed" : "Not appointed"
            });
        }
        JButton addStudent = button("Register student", ACCENT);
        JButton addLecturer = button("Register lecturer", new Color(62, 99, 153));
        JButton addTimetabler = button("Register timetabler", new Color(110, 82, 153));
        JButton appointTimetabler = button("Appoint Timetabler", new Color(83, 112, 78));
        addStudent.addActionListener(event -> createAccount("Student"));
        addLecturer.addActionListener(event -> createAccount("Lecturer"));
        addTimetabler.addActionListener(event -> createAccount("Timetabler"));
        appointTimetabler.addActionListener(event -> appointTimetabler());
        JPanel actions = actionBar(addStudent, addLecturer, addTimetabler, appointTimetabler);
        return page("User accounts", "Create accounts and appoint the Timetabler who manages the shared schedule.",
                tableBody("Temporary passwords appear once when an account is created. Appointing a different Timetabler transfers schedule editing access.",
                        table, actions));
    }

    private void appointTimetabler() {
        List<Timetabler> timetablers = db.getAllTimetablers();
        if (timetablers.isEmpty()) {
            showMessage("Register a Timetabler before making an appointment.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        JComboBox<Timetabler> selection = new JComboBox<>(timetablers.toArray(new Timetabler[0]));
        try {
            Timetabler current = db.getAppointedTimetabler();
            if (current != null) {
                selection.setSelectedItem(current);
            }
        } catch (DatabaseManager.DatabaseException exception) {
            showDatabaseFailure(exception);
            return;
        }
        JPanel form = formPanel("Appoint Timetabler", selection);
        if (JOptionPane.showConfirmDialog(frame, form, "Appoint Timetabler",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        Timetabler selected = (Timetabler) selection.getSelectedItem();
        if (!(currentUser instanceof CoD cod)) {
            showMessage("Only the CoD can appoint a Timetabler.", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            db.appointTimetabler(cod, selected);
            showMessage(selected.getName() + " is now appointed to manage the shared timetable.",
                    JOptionPane.INFORMATION_MESSAGE);
            showPage("Accounts");
        } catch (IllegalArgumentException | SecurityException exception) {
            showMessage(exception.getMessage(), JOptionPane.WARNING_MESSAGE);
        } catch (DatabaseManager.DatabaseException exception) {
            showDatabaseFailure(exception);
        }
    }

    private void createAccount(String role) {
        JTextField name = new JTextField();
        JTextField email = new JTextField();
        JTextField department = new JTextField("Computer Science");
        JPanel form = "Lecturer".equals(role)
                ? formPanel("Lecturer name", name, "Email address", email, "Department", department)
                : formPanel(role + " name", name, "Email address", email);
        String title = "Register " + role.toLowerCase(Locale.ROOT);
        if (JOptionPane.showConfirmDialog(frame, form, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        String accountName = name.getText().trim();
        String accountEmail = email.getText().trim();
        if (accountName.isEmpty() || accountEmail.isEmpty()) {
            showMessage("Name and email address are required.", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            DatabaseManager.CreatedAccount account = switch (role) {
                case "Student" -> db.createStudentAccount(accountName, accountEmail);
                case "Lecturer" -> db.createLecturerAccount(accountName, accountEmail, department.getText().trim());
                case "Timetabler" -> db.createTimetablerAccount(accountName, accountEmail);
                default -> throw new IllegalArgumentException("Unsupported account role.");
            };
            showTemporaryCredentials(role, account);
            showPage("Accounts");
        } catch (IllegalArgumentException exception) {
            showMessage(exception.getMessage(), JOptionPane.WARNING_MESSAGE);
        } catch (DatabaseManager.DatabaseException exception) {
            showDatabaseFailure(exception);
        }
    }

    private void showTemporaryCredentials(String role, DatabaseManager.CreatedAccount account) {
        JTextArea credentials = new JTextArea(
                role + " account created\n\n" +
                "ID: " + account.userId() + "\n" +
                "Temporary password: " + account.temporaryPassword() + "\n\n" +
                "Copy these details now and share them securely. The password will not be shown again.");
        credentials.setEditable(false);
        credentials.setLineWrap(true);
        credentials.setWrapStyleWord(true);
        credentials.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        credentials.setCaretPosition(0);
        JOptionPane.showMessageDialog(frame, new JScrollPane(credentials),
                "Save the initial credentials", JOptionPane.INFORMATION_MESSAGE);
    }

    private JPanel changePasswordPage() {
        JPasswordField currentPassword = new JPasswordField();
        JPasswordField newPassword = new JPasswordField();
        JPasswordField confirmPassword = new JPasswordField();
        JPanel form = new JPanel();
        form.setBackground(WHITE);
        form.setBorder(cardBorder());
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(fieldGroup("Current password", currentPassword));
        form.add(Box.createVerticalStrut(14));
        form.add(fieldGroup("New password (at least 8 characters)", newPassword));
        form.add(Box.createVerticalStrut(14));
        form.add(fieldGroup("Confirm new password", confirmPassword));
        form.add(Box.createVerticalStrut(20));

        JButton update = button("Update password", ACCENT);
        update.setAlignmentX(Component.LEFT_ALIGNMENT);
        update.addActionListener(event -> {
            String current = new String(currentPassword.getPassword());
            String updated = new String(newPassword.getPassword());
            String confirmed = new String(confirmPassword.getPassword());
            if (!updated.equals(confirmed)) {
                showMessage("The new password and confirmation do not match.", JOptionPane.WARNING_MESSAGE);
                newPassword.setText("");
                confirmPassword.setText("");
                return;
            }
            try {
                String result;
                if (currentUser instanceof Student student) {
                    result = db.changePassword(student, current, updated);
                } else if (currentUser instanceof Lecturer lecturer) {
                    result = db.changePassword(lecturer, current, updated);
                } else if (currentUser instanceof Timetabler timetabler) {
                    result = db.changePassword(timetabler, current, updated);
                } else {
                    return;
                }
                currentPassword.setText("");
                newPassword.setText("");
                confirmPassword.setText("");
                showResult(result);
                if (!result.startsWith("Error:")) {
                    showPage("Overview");
                }
            } catch (DatabaseManager.DatabaseException exception) {
                showDatabaseFailure(exception);
            }
        });
        form.add(update);
        JLabel note = new JLabel("Your password is stored securely and is not shared.");
        note.setForeground(MUTED);
        JPanel body = new JPanel(new BorderLayout(0, 14));
        body.setOpaque(false);
        body.add(note, BorderLayout.NORTH);
        body.add(form, BorderLayout.CENTER);
        return page("Change password", "Use your current password to set a new sign-in password.", body);
    }

    private void fillCreditTable(JTable table) {
        DefaultTableModel model = model(table);
        for (Student student : sortedStudents(db.getAllStudents())) {
            model.addRow(new Object[]{
                    student.getStudentId(), student.getName(), student.getCurrentCredits(),
                    student.getMinCredits(), student.getMaxCredits()
            });
        }
    }

    private void setCreditLimits() {
        JComboBox<Student> students = new JComboBox<>(sortedStudents(db.getAllStudents()).toArray(new Student[0]));
        JTextField min = new JTextField();
        JTextField max = new JTextField();
        students.addActionListener(event -> {
            Student selected = (Student) students.getSelectedItem();
            if (selected != null) {
                min.setText(String.valueOf(selected.getMinCredits()));
                max.setText(String.valueOf(selected.getMaxCredits()));
            }
        });
        if (students.getItemCount() > 0) {
            Student first = (Student) students.getSelectedItem();
            min.setText(String.valueOf(first.getMinCredits()));
            max.setText(String.valueOf(first.getMaxCredits()));
        }
        JPanel form = formPanel("Student", students, "Minimum credits", min, "Maximum credits", max);
        if (JOptionPane.showConfirmDialog(frame, form, "Set credit limits",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        Student selected = (Student) students.getSelectedItem();
        if (selected == null) {
            showMessage("There are no students available.", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Integer minValue = positiveInteger(min.getText(), "Minimum credits");
        Integer maxValue = positiveInteger(max.getText(), "Maximum credits");
        if (minValue == null || maxValue == null) {
            return;
        }
        if (minValue > maxValue || maxValue < selected.getCurrentCredits()) {
            showMessage("Minimum must not exceed maximum, and maximum must cover the current registered credits.",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            db.setCreditLimits(selected, minValue, maxValue);
            showMessage("Credit limits updated for " + selected.getName() + ".", JOptionPane.INFORMATION_MESSAGE);
            showPage("Credit limits");
        } catch (DatabaseManager.DatabaseException exception) {
            showDatabaseFailure(exception);
        }
    }

    private JPanel conflictReportPage() {
        JTextArea report = new JTextArea(scheduleGenerator.reportConflicts(CURRENT_SEMESTER));
        report.setEditable(false);
        report.setLineWrap(true);
        report.setWrapStyleWord(true);
        report.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        report.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        JScrollPane scroll = new JScrollPane(report);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(226, 231, 239)));
        JButton refresh = button("Refresh report", ACCENT);
        refresh.addActionListener(event -> report.setText(scheduleGenerator.reportConflicts(CURRENT_SEMESTER)));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(refresh);
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(actions, BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);
        return page("Conflict report", "Scheduling and lecturer assignment checks for " + CURRENT_SEMESTER + ".", body);
    }

    private JPanel page(String title, String subtitle, JComponent content) {
        JPanel panel = new JPanel(new BorderLayout(0, 20));
        panel.setBackground(BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(26, 30, 30, 30));
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(NAVY);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 25f));
        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setForeground(MUTED);
        subtitleLabel.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));
        heading.add(titleLabel);
        heading.add(subtitleLabel);
        panel.add(heading, BorderLayout.NORTH);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private JPanel tableBody(String description, JTable table, JPanel actions) {
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        JLabel note = new JLabel(description);
        note.setForeground(MUTED);
        body.add(note, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(226, 231, 239)));
        body.add(scroll, BorderLayout.CENTER);
        if (actions != null) {
            actions.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
            body.add(actions, BorderLayout.SOUTH);
        }
        return body;
    }

    private JPanel statCard(String title, String value, String detail) {
        JPanel card = new JPanel();
        card.setBackground(WHITE);
        card.setBorder(cardBorder());
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel caption = new JLabel(title);
        caption.setForeground(MUTED);
        caption.setFont(caption.getFont().deriveFont(13f));
        JLabel number = new JLabel(value);
        number.setForeground(NAVY);
        number.setFont(number.getFont().deriveFont(Font.BOLD, 25f));
        JLabel note = new JLabel(detail);
        note.setForeground(MUTED);
        note.setFont(note.getFont().deriveFont(11f));
        card.add(caption);
        card.add(Box.createVerticalStrut(10));
        card.add(number);
        card.add(Box.createVerticalStrut(6));
        card.add(note);
        return card;
    }

    private Border cardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 231, 239)),
                BorderFactory.createEmptyBorder(20, 22, 20, 22));
    }

    private JTable createTable(String... columns) {
        DefaultTableModel tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(tableModel);
        table.setRowHeight(32);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setShowVerticalLines(false);
        table.setGridColor(new Color(235, 238, 243));
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setBackground(new Color(239, 243, 248));
        table.getTableHeader().setForeground(NAVY);
        return table;
    }

    private DefaultTableModel model(JTable table) {
        return (DefaultTableModel) table.getModel();
    }

    private void fillCourseTable(JTable table, Collection<Course> courses) {
        DefaultTableModel model = model(table);
        for (Course course : sortedCourses(courses)) {
            Schedule schedule = course.getSchedule();
            model.addRow(new Object[]{
                    course.getCourseCode(), course.getTitle(), course.getCreditHours(),
                    course.getRemainingSeats() + " / " + course.getCapacity(),
                    course.getLecturer() == null ? "Unassigned" : course.getLecturer().getName(),
                    schedule == null ? "Not scheduled" : schedule.getTimeSlot() + " · " + schedule.getRoom(),
                    String.join(", ", course.getPrerequisites())
            });
        }
    }

    private JPanel actionBar(JButton... buttons) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        bar.setOpaque(false);
        for (JButton button : buttons) {
            bar.add(button);
        }
        return bar;
    }

    private JPanel formPanel(Object... labelAndFields) {
        JPanel form = new JPanel(new GridLayout(0, 2, 12, 12));
        form.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        for (int i = 0; i < labelAndFields.length; i += 2) {
            JLabel label = new JLabel(String.valueOf(labelAndFields[i]));
            label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
            form.add(label);
            Object value = labelAndFields[i + 1];
            if (value instanceof JComponent component) {
                form.add(component);
            } else {
                form.add(new JLabel(String.valueOf(value)));
            }
        }
        return form;
    }

    private JButton button(String text, Color background) {
        JButton button = new JButton(text);
        button.setForeground(WHITE);
        button.setBackground(background);
        button.setFocusPainted(false);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 13f));
        button.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        return button;
    }

    private void styleInput(JComponent field) {
        field.setFont(field.getFont().deriveFont(15f));
        field.setPreferredSize(new Dimension(250, 42));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(213, 220, 230)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
    }

    private List<String> selectedCodes(JTable table) {
        List<String> codes = new ArrayList<>();
        for (int selectedRow : table.getSelectedRows()) {
            int modelRow = table.convertRowIndexToModel(selectedRow);
            codes.add(String.valueOf(table.getModel().getValueAt(modelRow, 0)));
        }
        return codes;
    }

    private String selectedCode(JTable table) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(selectedRow);
        return String.valueOf(table.getModel().getValueAt(modelRow, 0));
    }

    private Course selectedCourse(JTable table) {
        String code = selectedCode(table);
        return code == null ? null : db.getCourse(code);
    }

    private List<Course> sortedCourses(Collection<Course> courses) {
        List<Course> sorted = new ArrayList<>(courses);
        sorted.sort(Comparator.comparing(Course::getCourseCode));
        return sorted;
    }

    private List<Student> sortedStudents(Collection<Student> students) {
        List<Student> sorted = new ArrayList<>(students);
        sorted.sort(Comparator.comparing(Student::getStudentId));
        return sorted;
    }

    private List<Lecturer> sortedLecturers(Collection<Lecturer> lecturers) {
        List<Lecturer> sorted = new ArrayList<>(lecturers);
        sorted.sort(Comparator.comparing(Lecturer::getLecturerId));
        return sorted;
    }

    private Integer positiveInteger(String value, String label) {
        Integer parsed = optionalPositiveInteger(value);
        if (parsed == null) {
            showMessage(label + " must be a positive whole number.", JOptionPane.WARNING_MESSAGE);
        }
        return parsed;
    }

    private Integer optionalPositiveInteger(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(value.trim());
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private int dayOrder(String day) {
        return switch (day) {
            case "Monday" -> 0;
            case "Tuesday" -> 1;
            case "Wednesday" -> 2;
            case "Thursday" -> 3;
            case "Friday" -> 4;
            default -> 5;
        };
    }

    private boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(frame, message, "Confirm action",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private void showResult(String message) {
        int kind = message.toLowerCase().contains("error")
                || message.toLowerCase().contains("could not")
                ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE;
        showMessage(message, kind);
    }

    private void showMessage(String message, int kind) {
        refreshStorageStatus();
        JOptionPane.showMessageDialog(frame, message, "CRSS", kind);
    }

    private void showDatabaseFailure(DatabaseManager.DatabaseException exception) {
        exception.printStackTrace();
        showMessage(exception.getMessage(), JOptionPane.ERROR_MESSAGE);
    }

    private String userName() {
        if (currentUser instanceof Student student) {
            return student.getName();
        }
        if (currentUser instanceof Lecturer lecturer) {
            return lecturer.getName();
        }
        if (currentUser instanceof CoD cod) {
            return cod.getName();
        }
        if (currentUser instanceof Timetabler timetabler) {
            return timetabler.getName();
        }
        return "";
    }

    private String userId() {
        if (currentUser instanceof Student student) {
            return student.getStudentId();
        }
        if (currentUser instanceof Lecturer lecturer) {
            return lecturer.getLecturerId();
        }
        if (currentUser instanceof CoD cod) {
            return cod.getCodId();
        }
        if (currentUser instanceof Timetabler timetabler) {
            return timetabler.getTimetablerId();
        }
        return "";
    }

    private String roleLabel() {
        if (currentUser instanceof Student) {
            return "Student workspace";
        }
        if (currentUser instanceof Lecturer) {
            return "Lecturer workspace";
        }
        if (currentUser instanceof Timetabler) {
            return "Timetabler workspace";
        }
        if (currentUser instanceof CoD) {
            return "Coordinator workspace";
        }
        return "CRSS workspace";
    }
}
