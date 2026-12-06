package com.eventpulse.ui;

import com.eventpulse.AppContext;
import com.eventpulse.exception.InvalidLoginException;
import com.eventpulse.model.Student;
import com.eventpulse.service.dto.StudentSignup;
import com.eventpulse.util.PreferenceSupport;
import com.eventpulse.ui.component.FormGrid;
import com.eventpulse.ui.component.Confetti;
import com.eventpulse.ui.component.GlowButton;
import com.eventpulse.ui.component.LoginHeroPanel;
import com.eventpulse.ui.component.MessageLabel;
import com.eventpulse.ui.component.RoundedPanel;
import com.eventpulse.ui.component.ThemeSwitcher;
import com.eventpulse.ui.component.ToastHost;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Arrays;
import java.util.prefs.Preferences;

/**
 * Premium sign-in for both real roles. The whole window is filled with the
 * living artwork, the brand story sits on the left and the form floats on a
 * glass card at the right - with role tabs, password reveal, remembered
 * username, validation, a loading state and student account recovery /
 * creation. Demo credentials are never shown.
 */
public class LoginFrame extends JFrame {

    public enum Portal {
        ADMIN("Administrator"),
        STUDENT("Student");

        private final String label;

        Portal(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    private static final Color ON_BRAND = new Color(0xD8DCEC);
    private static final Color ON_BRAND_MUTED = new Color(0x93A1BD);
    private static final Preferences PREFS = PreferenceSupport.node("com/eventpulse/login");

    private final AppContext context;
    private final LoginHeroPanel hero = new LoginHeroPanel(true);

    private final JTextField usernameField = Ui.field(18, "Enter username");
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JCheckBox showPassword = new JCheckBox("Show password");
    private final JCheckBox rememberUsername = new JCheckBox("Remember my username");
    private final MessageLabel message = new MessageLabel();
    private final JButton loginButton = new GlowButton("Sign in", GlowButton.Style.PRIMARY);
    private final JProgressBar loadingBar = new JProgressBar();
    private final JButton createAccountButton = Ui.link("Create student account");
    private final JButton forgotPasswordButton = Ui.link("Forgot password?");

    private final JLabel heading = Ui.label("Administrator sign in", 25, Font.BOLD, Theme.TEXT);
    private final JLabel caption = Ui.label("Manage events, students and attendance.", 13, Font.PLAIN, Theme.MUTED);
    private final JLabel usernameLabel = Ui.label("Username", 12, Font.BOLD, Theme.TEXT);

    private final PortalTab adminTab = new PortalTab("Administrator");
    private final PortalTab studentTab = new PortalTab("Student");
    private Portal portal = Portal.ADMIN;
    private boolean busy;

    public LoginFrame(AppContext context) {
        this.context = context;

        setTitle("EventPulse - Sign in");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1180, 760);
        setMinimumSize(new Dimension(1040, 700));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        hero.setLayout(new java.awt.GridLayout(1, 2));
        hero.add(buildBrandPanel());
        hero.add(buildFormPanel());
        add(hero, BorderLayout.CENTER);

        getRootPane().setDefaultButton(loginButton);
        loginButton.addActionListener(e -> attemptLogin());
        showPassword.addActionListener(e -> passwordField.setEchoChar(
                showPassword.isSelected() ? (char) 0 : '\u2022'));
        createAccountButton.addActionListener(e -> showCreateAccountDialog());
        forgotPasswordButton.addActionListener(e -> showForgotPasswordDialog());

        restoreRememberedUsername();
        selectPortal(Portal.ADMIN);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                hero.stopAnimation();
            }
        });
        SwingUtilities.invokeLater(usernameField::requestFocusInWindow);
    }

    /** Lets the screenshot helper (and tests) open a specific portal tab. */
    public void selectPortal(Portal target) {
        portal = target;
        adminTab.setSelected(target == Portal.ADMIN);
        studentTab.setSelected(target == Portal.STUDENT);
        boolean admin = target == Portal.ADMIN;
        heading.setText(admin ? "Administrator sign in" : "Student sign in");
        caption.setText(admin
                ? "Manage events, students and attendance."
                : "Explore events, registrations and your attendance.");
        usernameLabel.setText(admin ? "Username" : "USN / Student ID");
        usernameField.putClientProperty("JTextField.placeholderText",
                admin ? "Enter username" : "e.g. 1AB21CS001");
        createAccountButton.setVisible(!admin);
        forgotPasswordButton.setVisible(!admin);
        message.clear();
        revalidate();
        repaint();
        SwingUtilities.invokeLater(usernameField::requestFocusInWindow);
    }

    /**
     * Opens the seeded demo account directly. Used only by the browser
     * launcher's optional {@code ?demo=admin} shortcut.
     */
    public void openDemoPortal(String portalName) {
        SwingUtilities.invokeLater(() -> {
            if ("student".equalsIgnoreCase(portalName)) {
                selectPortal(Portal.STUDENT);
                usernameField.setText("1AB21CS001");
                passwordField.setText("student123");
            } else {
                selectPortal(Portal.ADMIN);
                usernameField.setText("admin");
                passwordField.setText("admin123");
            }
            attemptLogin();
        });
    }

    private JPanel buildBrandPanel() {
        JPanel brand = new JPanel(new BorderLayout());
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(34, 46, 34, 34));

        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.setOpaque(false);

        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel name = Ui.label("EventPulse", 28, Font.BOLD, Color.WHITE);
        JLabel tag = Ui.label("SMART COLLEGE EVENT COORDINATOR", 10, Font.BOLD, ON_BRAND_MUTED);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        tag.setAlignmentX(Component.LEFT_ALIGNMENT);
        brandText.add(name);
        brandText.add(Box.createVerticalStrut(3));
        brandText.add(tag);

        top.add(brandText, BorderLayout.WEST);
        top.add(new ThemeSwitcher(true, this::switchTheme), BorderLayout.EAST);
        brand.add(top, BorderLayout.NORTH);

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));

        JLabel headline = Ui.label("Every event. One pulse.", 31, Font.BOLD, Color.WHITE);
        JLabel line = Ui.label("A living campus calendar, from first seat to final report.", 13,
                Font.PLAIN, ON_BRAND);
        alignLeft(headline);
        alignLeft(line);
        bottom.add(headline);
        bottom.add(Box.createVerticalStrut(8));
        bottom.add(line);
        bottom.add(Box.createVerticalStrut(22));
        bottom.add(feature("Secure role-based portals for staff and students"));
        bottom.add(Box.createVerticalStrut(8));
        bottom.add(feature("Live capacity, duplicate and attendance rules"));
        bottom.add(Box.createVerticalStrut(8));
        bottom.add(feature("Real-time analytics and CSV reporting"));
        bottom.add(Box.createVerticalStrut(24));

        JPanel hintRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        hintRow.setOpaque(false);
        hintRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        RoundedPanel dot = new RoundedPanel();
        dot.setGradient(Theme.CYAN, Theme.VIOLET);
        dot.setOutlineColor(null);
        dot.setArc(999);
        dot.setPreferredSize(new Dimension(9, 9));
        dot.setMaximumSize(new Dimension(9, 9));
        hintRow.add(dot);
        JLabel dragHint = Ui.label("Move your cursor - the scene follows. Click it for sparkles.",
                11, Font.PLAIN, ON_BRAND_MUTED);
        hintRow.add(dragHint);
        bottom.add(hintRow);

        brand.add(bottom, BorderLayout.SOUTH);
        return brand;
    }

    private JLabel feature(String text) {
        JLabel label = Ui.label("\u2713   " + text, 13, Font.PLAIN, Color.WHITE);
        alignLeft(label);
        return label;
    }

    private JPanel buildFormPanel() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setOpaque(false);

        RoundedPanel card = new RoundedPanel(new GridBagLayout());
        card.setGradient(Theme.alpha(Theme.CARD, 238), Theme.alpha(Theme.CARD, 204));
        card.setOutlineColor(Theme.alpha(Theme.VIOLET, 92));
        card.setArc(28);
        card.setShadow(true);
        card.setShadowSize(24);
        card.setBorder(BorderFactory.createEmptyBorder(26, 30, 26, 30));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(380, 560));

        RoundedPanel tabs = new RoundedPanel(new FlowLayout(FlowLayout.CENTER, 4, 4));
        tabs.setFillColor(Theme.BACKGROUND);
        tabs.setOutlineColor(Theme.BORDER);
        tabs.setArc(999);
        tabs.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        tabs.setAlignmentX(Component.LEFT_ALIGNMENT);
        ButtonGroup group = new ButtonGroup();
        group.add(adminTab);
        group.add(studentTab);
        tabs.add(adminTab);
        tabs.add(studentTab);
        adminTab.addActionListener(e -> selectPortal(Portal.ADMIN));
        studentTab.addActionListener(e -> selectPortal(Portal.STUDENT));

        alignLeft(heading);
        alignLeft(caption);

        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        usernameField.setAlignmentX(Component.LEFT_ALIGNMENT);

        passwordField.setFont(Theme.font(Font.PLAIN, 14));
        passwordField.setEchoChar('\u2022');
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField.putClientProperty("JTextField.placeholderText", "Enter password");
        passwordField.addActionListener(e -> attemptLogin());

        showPassword.setOpaque(false);
        showPassword.setFont(Theme.font(Font.PLAIN, 12));
        showPassword.setForeground(Theme.MUTED);
        showPassword.setFocusPainted(false);
        showPassword.setAlignmentX(Component.LEFT_ALIGNMENT);

        rememberUsername.setOpaque(false);
        rememberUsername.setFont(Theme.font(Font.PLAIN, 12));
        rememberUsername.setForeground(Theme.MUTED);
        rememberUsername.setFocusPainted(false);
        rememberUsername.setAlignmentX(Component.LEFT_ALIGNMENT);

        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);

        loadingBar.setIndeterminate(true);
        loadingBar.setVisible(false);
        loadingBar.setBorderPainted(false);
        loadingBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 4));
        loadingBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        loadingBar.setForeground(Theme.CYAN);

        message.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        message.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel options = new JPanel(new BorderLayout());
        options.setOpaque(false);
        options.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        options.setAlignmentX(Component.LEFT_ALIGNMENT);
        options.add(showPassword, BorderLayout.WEST);
        options.add(rememberUsername, BorderLayout.EAST);

        JPanel links = new JPanel(new BorderLayout());
        links.setOpaque(false);
        links.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        links.setAlignmentX(Component.LEFT_ALIGNMENT);
        links.add(createAccountButton, BorderLayout.WEST);
        links.add(forgotPasswordButton, BorderLayout.EAST);
        createAccountButton.setFont(Theme.font(Font.BOLD, 12));
        forgotPasswordButton.setFont(Theme.font(Font.BOLD, 12));

        JLabel security = Ui.label("Passwords are protected with salted PBKDF2 hashing.", 11,
                Font.PLAIN, Theme.FAINT);
        alignLeft(security);

        form.add(tabs);
        form.add(Box.createVerticalStrut(26));
        form.add(heading);
        form.add(Box.createVerticalStrut(5));
        form.add(caption);
        form.add(Box.createVerticalStrut(26));
        form.add(usernameLabel);
        form.add(Box.createVerticalStrut(6));
        form.add(usernameField);
        form.add(Box.createVerticalStrut(14));
        JLabel passwordLabel = Ui.label("Password", 12, Font.BOLD, Theme.TEXT);
        alignLeft(passwordLabel);
        form.add(passwordLabel);
        form.add(Box.createVerticalStrut(6));
        form.add(passwordField);
        form.add(Box.createVerticalStrut(8));
        form.add(options);
        form.add(Box.createVerticalStrut(6));
        form.add(message);
        form.add(Box.createVerticalStrut(4));
        form.add(loginButton);
        form.add(Box.createVerticalStrut(6));
        form.add(loadingBar);
        form.add(Box.createVerticalStrut(8));
        form.add(links);
        form.add(Box.createVerticalGlue());
        form.add(security);

        card.add(form);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.CENTER;
        wrapper.add(card, gbc);
        return wrapper;
    }

    private static void alignLeft(JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    private void restoreRememberedUsername() {
        String saved = PREFS == null ? "" : PREFS.get("username", "");
        if (!saved.isBlank()) {
            usernameField.setText(saved);
            rememberUsername.setSelected(true);
        }
    }

    private void rememberUsername() {
        if (PREFS == null) {
            return;
        }
        if (rememberUsername.isSelected()) {
            PREFS.put("username", usernameField.getText().trim());
        } else {
            PREFS.remove("username");
        }
    }

    private void attemptLogin() {
        if (busy) {
            return;
        }
        message.clear();
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        char[] password = passwordField.getPassword();
        if (username.isEmpty()) {
            message.error(portal == Portal.ADMIN ? "Username is required." : "USN is required.");
            usernameField.requestFocusInWindow();
            return;
        }
        if (password.length == 0) {
            message.error("Password is required.");
            passwordField.requestFocusInWindow();
            return;
        }

        Portal target = portal;
        setBusy(true);
        new SwingWorker<Void, Void>() {
            private Exception failure;

            @Override
            protected Void doInBackground() {
                try {
                    if (target == Portal.ADMIN) {
                        context.authService.loginAdmin(username, password);
                    } else {
                        context.authService.loginStudent(username, password);
                    }
                } catch (Exception ex) {
                    failure = ex;
                }
                return null;
            }

            @Override
            protected void done() {
                Arrays.fill(password, '\0');
                setBusy(false);
                if (failure != null) {
                    showLoginError(failure);
                    return;
                }
                rememberUsername();
                if (com.eventpulse.util.WebRuntime.isWeb()) {
                    System.out.println("[web] login accepted for " + username + " (" + target + ")");
                    System.out.flush();
                }
                openWorkspace(target);
            }
        }.execute();
    }

    private void showLoginError(Exception failure) {
        String text = failure.getMessage() == null || failure.getMessage().isBlank()
                ? "Could not sign in. Please try again."
                : failure.getMessage();
        message.error(text);
        passwordField.setText("");
        passwordField.requestFocusInWindow();
    }

    private void setBusy(boolean working) {
        busy = working;
        loginButton.setEnabled(!working);
        usernameField.setEnabled(!working);
        passwordField.setEnabled(!working);
        adminTab.setEnabled(!working);
        studentTab.setEnabled(!working);
        showPassword.setEnabled(!working);
        rememberUsername.setEnabled(!working);
        createAccountButton.setEnabled(!working);
        forgotPasswordButton.setEnabled(!working);
        loadingBar.setVisible(working);
        loginButton.setText(working ? "Signing in..." : "Sign in");
    }

    private void openWorkspace(Portal target) {
        hero.stopAnimation();
        dispose();
        JFrame workspace = target == Portal.ADMIN
                ? new MainFrame(context)
                : new StudentMainFrame(context);
        workspace.setVisible(true);
        if (com.eventpulse.util.WebRuntime.isWeb()) {
            System.out.println("[web] workspace opened for " + target);
            System.out.flush();
        }
        SwingUtilities.invokeLater(() -> {
            ToastHost.success(workspace.getContentPane(), target == Portal.ADMIN
                    ? "Signed in as administrator. Let us make today count."
                    : "Welcome back to EventPulse. Your next event is waiting.");
            Confetti.burst(workspace.getContentPane());
        });
    }

    /** Applies the chosen appearance and rebuilds the sign-in window. */
    private void switchTheme(Theme.Mode mode) {
        Theme.setMode(mode);
        Theme.install(mode);
        Portal current = portal;
        String username = usernameField.getText();
        LoginFrame next = new LoginFrame(context);
        next.selectPortal(current);
        next.usernameField.setText(username);
        next.setVisible(true);
        dispose();
    }

    private void showCreateAccountDialog() {
        JTextField usn = Ui.field(16, "e.g. 1AB21CS001");
        JTextField name = Ui.field(16, "Full name");
        JComboBox<String> department = new JComboBox<>(new String[]{
                "CSE", "ISE", "ECE", "EEE", "Mechanical", "Civil", "Other"});
        JSpinner semester = new JSpinner(new SpinnerNumberModel(1, 1, 8, 1));
        JTextField email = Ui.field(16, "name@college.edu");
        JPasswordField password = new JPasswordField(16);
        JPasswordField confirm = new JPasswordField(16);
        password.setEchoChar('\u2022');
        confirm.setEchoChar('\u2022');

        FormGrid grid = new FormGrid();
        grid.addRow("USN", usn);
        grid.addRow("Full name", name);
        grid.addRow("Department", department);
        grid.addRow("Semester", semester);
        grid.addRow("Email", email);
        grid.addRow("Password", password);
        grid.addRow("Confirm", confirm);

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        panel.add(grid, BorderLayout.NORTH);
        JLabel note = Ui.label("Use at least 8 characters. You will be signed in automatically.",
                11, Font.PLAIN, Theme.MUTED);
        panel.add(note, BorderLayout.SOUTH);

        while (true) {
            int choice = JOptionPane.showConfirmDialog(this, panel, "Create student account",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                Student student = context.studentService.signup(new StudentSignup(
                        usn.getText(), name.getText(), String.valueOf(department.getSelectedItem()),
                        (Integer) semester.getValue(), email.getText(),
                        password.getPassword(), confirm.getPassword()));
                context.authService.loginStudent(student.getUsn(), password.getPassword());
                dispose();
                StudentMainFrame workspace = new StudentMainFrame(context);
                workspace.setVisible(true);
                SwingUtilities.invokeLater(() -> {
                    ToastHost.success(workspace.getContentPane(),
                            "Account created. Welcome to EventPulse, " + student.getName() + ".");
                    Confetti.burst(workspace.getContentPane());
                });
                return;
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, friendly(ex.getMessage()),
                        "Could not create account", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showForgotPasswordDialog() {
        if (portal == Portal.ADMIN) {
            JOptionPane.showMessageDialog(this,
                    "Administrator passwords are changed from Settings after signing in.\n"
                            + "If you cannot sign in, contact the system administrator.",
                    "Forgot password", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JTextField usn = Ui.field(16, "Your USN");
        JTextField email = Ui.field(16, "Registered email");
        JPasswordField password = new JPasswordField(16);
        JPasswordField confirm = new JPasswordField(16);
        password.setEchoChar('\u2022');
        confirm.setEchoChar('\u2022');

        FormGrid grid = new FormGrid();
        grid.addRow("USN", usn);
        grid.addRow("Email", email);
        grid.addRow("New password", password);
        grid.addRow("Confirm", confirm);

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setOpaque(false);
        panel.add(grid, BorderLayout.NORTH);
        panel.add(Ui.label("Your USN and the email on your student record must match.",
                11, Font.PLAIN, Theme.MUTED), BorderLayout.SOUTH);

        while (true) {
            int choice = JOptionPane.showConfirmDialog(this, panel, "Reset student password",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                context.studentService.resetPasswordWithEmail(usn.getText(), email.getText(),
                        password.getPassword(), confirm.getPassword());
                usernameField.setText(usn.getText().trim().toUpperCase());
                passwordField.setText("");
                selectPortal(Portal.STUDENT);
                message.success("Password reset. Sign in with your new password.");
                return;
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, friendly(ex.getMessage()),
                        "Could not reset password", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private static String friendly(String message) {
        return message == null || message.isBlank() ? "An unexpected error occurred." : message;
    }

    /** Rounded segmented tab with a gradient fill while selected. */
    private static final class PortalTab extends JToggleButton {
        PortalTab(String text) {
            super(text);
            setFont(Theme.font(Font.BOLD, 13));
            setContentAreaFilled(false);
            setBorder(BorderFactory.createEmptyBorder(9, 22, 9, 22));
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setOpaque(false);
            addItemListener(e -> repaint());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int arc = getHeight();
            if (isSelected()) {
                g2.setPaint(new GradientPaint(0, 0, Theme.VIOLET, getWidth(), getHeight(), Theme.ACCENT_DARK));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                g2.setColor(Theme.alpha(Color.WHITE, 50));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            } else if (getModel().isRollover()) {
                g2.setColor(Theme.alpha(Theme.VIOLET, 18));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            }
            g2.dispose();
            setForeground(isSelected() ? Color.WHITE : Theme.MUTED);
            super.paintComponent(g);
        }
    }
}
